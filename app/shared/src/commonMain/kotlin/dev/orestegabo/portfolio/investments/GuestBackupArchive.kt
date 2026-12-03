package dev.orestegabo.portfolio.investments

import kotlin.io.encoding.Base64
import kotlinx.datetime.LocalDate

internal const val MAX_GUEST_BACKUP_FILES = 100
private const val GUEST_BACKUP_FORMAT = "StructGuestBackup"
private const val GUEST_BACKUP_VERSION = 1

/**
 * Admits an archive before the live workspace is read or changed. File staging and durable replacement belong to the
 * repository; this owner validates the payload and wipes decoded bytes.
 */
internal class GuestBackupArchive
private constructor(
    val workspace: JsonRecord,
    val documents: List<JsonRecord>,
    private val files: List<ArchivedPdf>,
) {
    private data class ArchivedPdf(val fileId: String, val content: String)

    val fileIds: List<String>
        get() = files.map { it.fileId }

    suspend fun <T> withDecodedFiles(block: suspend (Map<String, ByteArray>) -> T): T {
        val decoded = mutableMapOf<String, ByteArray>()
        try {
            for (file in files) {
                val content = Base64.decode(file.content)
                // Retain ownership before validation so partially admitted archives are wiped too.
                decoded[file.fileId] = content
                validatePdfEnvelope(content)
                require(
                    documents
                        .filter { it.text("localFileId") == file.fileId }
                        .all {
                            it.text("sha256") == importPdfDigest(content)
                        },
                ) {
                    "Backup PDF integrity check failed."
                }
            }
            return block(decoded)
        } finally {
            decoded.values.forEach { it.fill(0) }
        }
    }

    companion object {
        fun encode(workspace: JsonRecord, files: List<JsonRecord>): ByteArray =
            JsonRecord()
                .put("format", GUEST_BACKUP_FORMAT)
                .put("version", GUEST_BACKUP_VERSION)
                .put("workspace", workspace)
                .put("files", JsonList(files))
                .toString()
                .encodeToByteArray()

        fun read(bytes: ByteArray, today: () -> LocalDate): GuestBackupArchive {
            require(bytes.size in 1..BACKUP_MAX_BYTES)
            val archive = JsonRecord(bytes.decodeToString(throwOnInvalidSequence = true))
            require(
                archive.text("format") == GUEST_BACKUP_FORMAT && archive.optInt("version") == GUEST_BACKUP_VERSION,
            ) {
                "Unsupported backup version."
            }
            val restored = archive.getJSONObject("workspace")
            validateWorkspace(restored)
            replayLedger(restored, today)
            val documents = restored.rows("documents")
            val files = archive.rows("files")
            require(
                documents.size <= MAX_GUEST_BACKUP_FILES &&
                    files.size <= MAX_GUEST_BACKUP_FILES &&
                    files.size == archive.getJSONArray("files").length(),
            )
            require(
                files.map { it.text("fileId") }.distinct().size == files.size &&
                    documents.map { it.text("localFileId") }.toSet() == files.map { it.text("fileId") }.toSet(),
            )
            return GuestBackupArchive(
                restored,
                documents,
                files.map { ArchivedPdf(it.text("fileId"), it.text("content")) },
            )
        }

        private fun validateWorkspace(restored: JsonRecord) {
            // Backup restore deliberately requires the current schema; ordinary load owns migrations.
            require(
                restored.text("workspace") == GuestPortfolioSchema.WORKSPACE &&
                    restored.optInt("schemaVersion") == GuestPortfolioSchema.SCHEMA &&
                    restored.rows("pendingFiles").isEmpty(),
            ) {
                "Unsupported backup workspace."
            }
            require(
                restored.getJSONArray("pendingFiles").length() == 0 &&
                    !restored.getJSONObject("metadata").optBoolean("deletionRequested"),
            )
            require(restored.toString().encodeToByteArray().size <= GUEST_STORE_MAX_BYTES) {
                "Backup workspace is too large."
            }
            GuestPortfolioSchema.validate(restored)
        }

        private fun replayLedger(restored: JsonRecord, today: () -> LocalDate) {
            val ledger = restored.getJSONObject("metadata").rows("cashLedger")
            val checked = mutableListOf<JsonRecord>()
            // Replay in stored encounter order: each sale consumes the previous rounded allocations.
            for (entry in ledger) {
                checked +=
                    validateLedgerEntry(entry, restored.rows("holdings"), checked, today())
                        .put("id", entry.text("id"))
                        .put("createdAt", entry.text("createdAt"))
            }
            restored.put(
                "metadata",
                JsonRecord(restored.getJSONObject("metadata").toString()).put("cashLedger", JsonList(checked)),
            )
        }
    }
}
