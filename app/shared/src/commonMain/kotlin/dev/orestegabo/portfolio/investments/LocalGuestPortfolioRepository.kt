@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.investments.GuestPortfolioSchema.SCHEMA
import dev.orestegabo.portfolio.investments.GuestPortfolioSchema.WORKSPACE
import dev.orestegabo.portfolio.investments.GuestPortfolioSchema.normalizeBond
import dev.orestegabo.portfolio.investments.GuestPortfolioSchema.normalizeShare
import dev.orestegabo.portfolio.investments.GuestPortfolioSchema.validId
import dev.orestegabo.portfolio.investments.GuestPortfolioSchema.validate
import dev.orestegabo.portfolio.investments.GuestPortfolioSchema.validateDocument
import kotlin.io.encoding.Base64
import kotlin.time.Clock
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

private const val DELETION_BATCH_SIZE = 100
// Leave space for archive framing in addition to the manifest and Base64-encoded PDF bodies.
private const val BACKUP_ENVELOPE_RESERVE_BYTES = 4096
private const val MAX_LOCAL_LEDGER_ENTRIES = 5000
private val ledgerIdPattern = Regex("[A-Za-z0-9-]{1,80}")

private data class LoadedGuestWorkspace(val root: JsonRecord, val migrated: Boolean)

private enum class GuestPdfKind(val documentKind: String, val collection: String, val recordKind: String) {
    BOND("bond", "purchases", "bond"),
    EQUITY("equity", "holdings", "share"),
}

/** Single application-scoped writer. No network, account identity, price source or sample dependency. */
class LocalGuestPortfolioRepository(
    private val storage: GuestSnapshotStorage,
    private val now: () -> String = { Clock.System.now().toString() },
    private val newId: () -> String = { Uuid.random().toString() },
    private val today: () -> LocalDate = { Today },
    private val workDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val documentStorage: GuestDocumentStorage? = null,
) : GuestPortfolioRepository {
    private val mutex = Mutex()

    private suspend fun <T> locked(block: suspend () -> T): T =
        withContext(workDispatcher) {
            mutex.withLock { block() }
        }

    override suspend fun load(): GuestPortfolio = locked {
        val (root, migrated) = read()
        if (migrated) persist(root)
        cleanPending(root)
        view(root)
    }

    override suspend fun setInvestmentGoal(goal: InvestmentGoal): GuestPortfolio = update { root ->
        val metadata = JsonRecord(root.getJSONObject("metadata").toString())
        metadata
            .put("monthlyTarget", goal.monthlyAmount)
            .put("yearlyTarget", goal.yearlyAmount)
            .put("goalPeriod", goal.period.key)
        root.put("metadata", metadata)
    }

    override suspend fun setMonthlyTarget(amount: Long): GuestPortfolio = update { root ->
        require(validInvestmentTarget(amount))
        root.put("metadata", JsonRecord(root.getJSONObject("metadata").toString()).put("monthlyTarget", amount))
    }

    override suspend fun deleteAll(): GuestPortfolio = locked {
        try {
            val (root, _) = read()
            cleanPending(root)
            erase(root)
            view(root)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            throw GuestDataDeletionException()
        }
    }

    /** A durable deletion intent resumes only after a valid manifest read. Batches retain v3 bounds. */
    private suspend fun erase(root: JsonRecord) {
        root.put(
            "metadata",
            JsonRecord(root.getJSONObject("metadata").toString())
                .put("cashLedger", JsonList())
                .put("deletionRequested", true),
        )
        for (key in listOf("purchases", "holdings", "receipts")) root.put(key, JsonList())
        commit(root)
        while (root.rows("documents").isNotEmpty()) {
            val docs = root.rows("documents")
            val remaining = docs.drop(DELETION_BATCH_SIZE)
            root.put("documents", JsonList(remaining))
            root.put(
                "pendingFiles",
                JsonList(
                    docs
                        .take(DELETION_BATCH_SIZE)
                        .map { it.text("localFileId") }
                        .distinct()
                        .filter { file -> remaining.none { it.text("localFileId") == file } },
                ),
            )
            commit(root)
            cleanPending(root)
        }
        root.put("metadata", JsonRecord().put("createdAt", now()).put("updatedAt", now()))
        commit(root)
    }

    override suspend fun documentBytes(id: String): ByteArray = locked {
        val (root, _) = read()
        val doc = root.rows("documents").singleOrNull { it.text("id") == id } ?: error("Local PDF not found.")
        val bytes =
            requireNotNull(requireNotNull(documentStorage).read(doc.text("localFileId"))) {
                "Original PDF is unavailable."
            }
        try {
            validatePdfEnvelope(bytes)
            require(importPdfDigest(bytes) == doc.text("sha256")) { "Local PDF integrity check failed." }
            bytes
        } catch (failure: Throwable) {
            bytes.fill(0)
            throw failure
        }
    }

    override suspend fun deleteDocument(id: String): GuestPortfolio = locked {
        val (root, _) = read()
        cleanPending(root)
        val doc = root.rows("documents").singleOrNull { it.text("id") == id } ?: error("Local PDF not found.")
        root.put("documents", JsonList(root.rows("documents").filterNot { it.text("id") == id }))
        for (key in listOf("purchases", "holdings")) {
            root.put(
                key,
                JsonList(
                    root.rows(key).map { row ->
                        row.optJSONArray("documentIds")?.let { refs ->
                            row.put(
                                "documentIds",
                                JsonList((0 until refs.length()).map { refs.getString(it) }.filterNot { it == id }),
                            )
                        }
                        row
                    },
                ),
            )
        }
        val stillReferenced = root.rows("documents").any { it.text("localFileId") == doc.text("localFileId") }
        root.put("pendingFiles", JsonList(if (stillReferenced) emptyList() else listOf(doc.text("localFileId"))))
        commit(root)
        cleanPending(root)
        view(root)
    }

    override suspend fun importPdf(
        bytes: ByteArray,
        fileName: String,
        kind: String,
        body: JsonRecord,
        targetId: String?,
    ): GuestPortfolio = locked {
        val type =
            when (kind) {
                "bond" -> GuestPdfKind.BOND
                "equity" -> GuestPdfKind.EQUITY
                else -> throw IllegalArgumentException("Unsupported guest PDF type.")
            }
        validatePdfEnvelope(bytes)
        val blobs = requireNotNull(documentStorage)
        val digest = importPdfDigest(bytes)
        val (root, _) = read()
        cleanPending(root)
        val normalized =
            when (type) {
                GuestPdfKind.BOND -> normalizeBond(body)
                GuestPdfKind.EQUITY -> normalizeShare(body)
            }
        if (normalized.text("isin").isBlank()) {
            throw GuestPdfReviewException("Enter the ISIN before saving an imported investment.")
        }
        val priorCopies = root.rows("documents").filter { it.text("sha256") == digest }
        require(priorCopies.size <= 1) { "Multiple stored copies require review before importing this PDF." }
        val prior = priorCopies.singleOrNull()
        val priorId = prior?.text("id")
        if (priorId != null && (root.rows("purchases") + root.rows("holdings")).any { it.hasDocument(priorId) }) {
            retainOriginalPdf(blobs, prior.text("localFileId"), bytes, digest)
            return@locked view(root) // Never duplicate or overwrite the linked financial event.
        }
        requireMatchingImportTarget(root, type, normalized, targetId)
        val doc = prior ?: newDocumentRecord(fileName, type.documentKind, digest)
        validateDocument(doc)
        val fileId = doc.text("localFileId")
        // Persist intent before bytes. Interrupted, uncommitted files are deleted on the next valid load.
        if (prior == null) {
            root.put("pendingFiles", JsonList(listOf(fileId)))
            persist(root)
            blobs.write(fileId, bytes)
        } else {
            retainOriginalPdf(blobs, fileId, bytes, digest)
        }
        if (prior == null) root.put("documents", JsonList(root.rows("documents") + doc))
        attachImportedDocument(root, type, normalized, targetId, doc.text("id"))
        root.put("pendingFiles", JsonList())
        commit(root)
        view(root)
    }

    private fun requireMatchingImportTarget(
        root: JsonRecord,
        type: GuestPdfKind,
        normalized: JsonRecord,
        targetId: String?,
    ) {
        val records = root.rows(type.collection)
        val candidates = guestPdfCandidates(normalized, type.documentKind, records)
        if (candidates.isNotEmpty() && targetId == null) {
            throw GuestPdfReviewException("Choose the existing purchase before attaching this PDF.")
        }
        if (targetId == null) return
        if (candidates.none { it.text("id") == targetId }) {
            throw GuestPdfReviewException("The selected purchase does not match this PDF.")
        }
        val existing = records.single { it.text("id") == targetId }
        val moneyKeys =
            when (type) {
                GuestPdfKind.BOND ->
                    listOf(
                        "faceValue",
                        "pricePercent",
                        "feesPaid",
                        "accruedInterestPaid",
                        "couponRate",
                        "withholdingTaxRate",
                    )
                GuestPdfKind.EQUITY ->
                    listOf("shares", "pricePerShare", "grossConsideration", "totalCharges", "netAmountPayable")
            }
        val textKeys = if (type == GuestPdfKind.BOND) listOf("maturityDate", "firstCouponDate") else listOf("ticker")
        val changedTerms =
            textKeys.any {
                existing.text(it).isNotBlank() &&
                    normalized.text(it).isNotBlank() &&
                    existing.text(it) != normalized.text(it)
            } ||
                type == GuestPdfKind.BOND &&
                    existing.optDouble("couponFrequency") != normalized.optDouble("couponFrequency")
        if (changedTerms || moneyKeys.any { existing.optDouble(it) != normalized.optDouble(it) }) {
            throw GuestPdfReviewException("The existing figures differ. Correct the purchase before linking this PDF.")
        }
    }

    private fun newDocumentRecord(fileName: String, kind: String, digest: String): JsonRecord =
        JsonRecord()
            .put("id", id("document"))
            .put("localFileId", newId())
            .put("fileName", importDisplayName(fileName).take(180))
            .put("mimeType", "application/pdf")
            .put("sha256", digest)
            .put("kind", kind)
            .put("createdAt", now())
            .put("updatedAt", now())

    /** A reviewed re-import repairs a missing original, but never replaces bytes with a different digest. */
    private suspend fun retainOriginalPdf(
        blobs: GuestDocumentStorage,
        fileId: String,
        bytes: ByteArray,
        digest: String,
    ) {
        val retained = blobs.read(fileId)
        if (retained == null) {
            blobs.write(fileId, bytes)
        } else {
            try {
                require(importPdfDigest(retained) == digest) { "Local PDF integrity check failed." }
            } finally {
                retained.fill(0)
            }
        }
    }

    private fun attachImportedDocument(
        root: JsonRecord,
        type: GuestPdfKind,
        normalized: JsonRecord,
        targetId: String?,
        documentId: String,
    ) {
        val old = root.rows(type.collection).firstOrNull { it.text("id") == targetId }
        val refs = old?.optJSONArray("documentIds")?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
        // Attaching evidence must not replace existing notes, tax choices or other saved metadata.
        val record = old?.let { JsonRecord(it.toString()) } ?: normalized
        if (
            type == GuestPdfKind.BOND &&
                InvestmentStatus.fromWireOrNull(old?.text("status")) == InvestmentStatus.SUBMITTED &&
                InvestmentStatus.fromWireOrNull(normalized.text("status")) == InvestmentStatus.ACTIVE
        ) {
            record.put("status", InvestmentStatus.ACTIVE.wireValue)
        }
        record.put("documentIds", JsonList((refs + documentId).distinct()))
        upsert(root, type.collection, type.recordKind, record, targetId)
    }

    private suspend fun commit(root: JsonRecord) {
        root.put("revision", root.getInt("revision") + 1)
        root.put("metadata", JsonRecord(root.getJSONObject("metadata").toString()).put("updatedAt", now()))
        validate(root)
        persist(root)
    }

    private suspend fun cleanPending(root: JsonRecord) {
        val pending = root.getJSONArray("pendingFiles")
        if (pending.length() == 0) return
        val blobs = requireNotNull(documentStorage) { "Local PDF storage is unavailable." }
        withContext(NonCancellable) {
            for (i in 0 until pending.length()) blobs.delete(pending.getString(i))
            root.put("pendingFiles", JsonList())
            persist(root)
        }
    }

    override suspend fun saveBond(record: JsonRecord, id: String?) = update { root ->
        require(!record.has("id") || record.text("id") == id) { "Only local records can be edited here." }
        upsert(root, "purchases", "bond", normalizeBond(record), id)
    }

    override suspend fun saveShare(record: JsonRecord, id: String?) = update { root ->
        require(!record.has("id") || record.text("id") == id) { "Only local records can be edited here." }
        upsert(root, "holdings", "share", normalizeShare(record), id)
    }

    override suspend fun deleteBond(id: String) = update { root ->
        remove(root, "purchases", "bond", id)
        root.put("receipts", JsonList(root.rows("receipts").filterNot { it.text("purchaseId") == id }))
    }

    override suspend fun deleteShare(id: String) = update { remove(it, "holdings", "share", id) }

    override suspend fun saveDocumentReference(record: JsonRecord, id: String?) = update { root ->
        val ref = JsonRecord()
        for (key in listOf("fileName", "mimeType", "sha256", "localFileId")) ref.put(key, record.text(key))
        validateDocument(ref)
        upsert(root, "documents", "document", ref, id)
    }

    override suspend fun setReceipt(purchaseId: String, dueDate: String, received: Boolean) = update { root ->
        val bond = root.rows("purchases").singleOrNull { it.text("id") == purchaseId } ?: error("Bond not found.")
        val date = requireNotNull(calendarDate(dueDate)) { "Invalid coupon date." }
        require(
            InvestmentStatus.fromWireOrNull(bond.text("status")) in
                listOf(InvestmentStatus.ACTIVE, InvestmentStatus.MATURED) &&
                date <= today() &&
                date in couponSchedule(requireNotNull(bond.terms())),
        ) {
            "Only a due coupon for an active bond can be recorded."
        }
        val rows = root.rows("receipts")
        val existing = rows.singleOrNull { it.text("purchaseId") == purchaseId && it.text("dueDate") == dueDate }
        val receipt =
            JsonRecord()
                .put("id", existing?.text("id") ?: id("receipt"))
                .put("purchaseId", purchaseId)
                .put("dueDate", dueDate)
                .put("received", received)
                .put("method", "manual")
                .put("amount", existing?.optDouble("amount") ?: requireNotNull(bond.terms()).netCouponPayment())
                .put("currency", bond.text("currency"))
                .put("createdAt", existing?.text("createdAt") ?: now())
                .put("updatedAt", now())
        root.put(
            "receipts",
            JsonList(rows.filterNot { it.text("purchaseId") == purchaseId && it.text("dueDate") == dueDate } + receipt),
        )
    }

    override suspend fun saveLedgerEntry(entry: JsonRecord) = update { root ->
        val prior = root.getJSONObject("metadata").rows("cashLedger")
        val id = entry.text("id")
        require(id.matches(ledgerIdPattern)) { "Invalid transaction identity." }
        val normalized =
            validateLedgerEntry(entry, root.rows("holdings"), prior.filterNot { it.text("id") == id }, today())
                .put("id", id)
                .put("createdAt", now())
        val existing = prior.singleOrNull { it.text("id") == id }
        if (existing != null) {
            require(
                listOf("kind", "date", "currency", "holdingId", "shares", "price", "fees", "tax", "amount", "note")
                    .all {
                        !entry.has(it) || normalized.text(it) == existing.text(it)
                    },
            ) {
                "This transaction identity is already in use."
            }
        } else {
            require(prior.size < MAX_LOCAL_LEDGER_ENTRIES) { "Local transaction storage is full." }
            root.getJSONObject("metadata").let {
                root.put("metadata", JsonRecord(it.toString()).put("cashLedger", JsonList(prior + normalized)))
            }
        }
    }

    override suspend fun deleteLedgerEntry(id: String) = update { root ->
        val metadata = root.getJSONObject("metadata")
        require(metadata.rows("cashLedger").any { it.text("id") == id }) { "Transaction not found." }
        root.put(
            "metadata",
            JsonRecord(metadata.toString())
                .put("cashLedger", JsonList(metadata.rows("cashLedger").filterNot { it.text("id") == id })),
        )
    }

    override suspend fun exportBackup(): ByteArray = locked {
        val (root, _) = read()
        cleanPending(root)
        GuestBackupArchive.encode(root, backupFiles(root))
    }

    private suspend fun backupFiles(root: JsonRecord): List<JsonRecord> {
        val docs = root.rows("documents")
        require(docs.size <= MAX_GUEST_BACKUP_FILES) { "A backup supports up to 100 PDFs." }
        var total = root.toString().encodeToByteArray().size
        return docs
            .distinctBy { it.text("localFileId") }
            .map { doc ->
                val bytes =
                    requireNotNull(documentStorage?.read(doc.text("localFileId"))) {
                        "A saved PDF is missing. Repair it before creating a backup."
                    }
                try {
                    validatePdfEnvelope(bytes)
                    require(importPdfDigest(bytes) == doc.text("sha256"))
                    // Base64 emits four characters per three input bytes, including final padding.
                    total += ((bytes.size + 2) / 3) * 4
                    require(total < BACKUP_MAX_BYTES - BACKUP_ENVELOPE_RESERVE_BYTES) {
                        "The backup exceeds the 48 MB limit."
                    }
                    JsonRecord().put("fileId", doc.text("localFileId")).put("content", Base64.encode(bytes))
                } finally {
                    bytes.fill(0)
                }
            }
    }

    override suspend fun restoreBackup(bytes: ByteArray): GuestPortfolio = locked {
        val archive = GuestBackupArchive.read(bytes, today)
        archive.withDecodedFiles { decoded ->
            restoreFiles(archive, decoded)
        }
    }

    /** Stage new files under fresh names before replacing the manifest; old names become cleanup intent. */
    private suspend fun restoreFiles(archive: GuestBackupArchive, decoded: Map<String, ByteArray>): GuestPortfolio {
        val restored = archive.workspace
        val (current, _) = read()
        cleanPending(current)
        val oldFiles = current.rows("documents").map { it.text("localFileId") }.distinct()
        require(oldFiles.size <= MAX_GUEST_BACKUP_FILES) { "Restore this backup into an empty guest workspace." }
        val staged = archive.fileIds.associateWith { Uuid.random().toString() }
        current.put("pendingFiles", JsonList(staged.values.toList()))
        persist(current)
        try {
            for ((original, target) in staged) {
                requireNotNull(documentStorage).write(target, decoded.getValue(original))
            }
            restored.put(
                "documents",
                JsonList(
                    archive.documents.map {
                        JsonRecord(it.toString()).put("localFileId", staged.getValue(it.text("localFileId")))
                    },
                ),
            )
            restored.put("pendingFiles", JsonList(oldFiles)).put("revision", current.getInt("revision") + 1)
            validate(restored)
            persist(restored)
        } catch (failure: Throwable) {
            runCatching { cleanPending(current) }
            throw failure
        }
        // A successful restore stays successful if old-file cleanup needs a later retry.
        runCatching { cleanPending(restored) }
        return view(restored)
    }

    private fun id(kind: String) = "guest:$kind:${newId()}".also { require(validId(it, kind)) }

    private suspend fun update(change: (JsonRecord) -> Unit): GuestPortfolio = locked {
        val (root, _) = read()
        cleanPending(root) // Read fresh. A failed load never permits an overwrite.
        change(root)
        root.put("revision", root.getInt("revision") + 1)
        root.getJSONObject("metadata").let { root.put("metadata", JsonRecord(it.toString()).put("updatedAt", now())) }
        validate(root)
        persist(root) // Publish only after successful durable commit.
        view(root)
    }

    private fun empty() =
        JsonRecord()
            .put("schemaVersion", SCHEMA)
            .put("workspace", WORKSPACE)
            .put("revision", 0)
            .put("metadata", JsonRecord().put("createdAt", now()).put("updatedAt", now()))
            .put("purchases", JsonList())
            .put("holdings", JsonList())
            .put("receipts", JsonList())
            .put("documents", JsonList())
            .put("pendingFiles", JsonList())

    private suspend fun read(): LoadedGuestWorkspace {
        val bytes = storage.read() ?: return LoadedGuestWorkspace(empty(), migrated = false)
        try {
            require(bytes.size in 1..GUEST_STORE_MAX_BYTES) { "Invalid guest storage size." }
            val root = JsonRecord(bytes.decodeToString(throwOnInvalidSequence = true))
            require(root.text("workspace") == WORKSPACE) { "Wrong local workspace." }
            val version = root.getDouble("schemaVersion")
            require(version in listOf(1.0, 2.0, 3.0, SCHEMA.toDouble())) {
                "Unsupported local storage version. Update the app; data was not changed."
            }
            if (version == 1.0) {
                // v1 contained purchases/holdings/metadata only; no financial fields are rewritten.
                require(!root.has("receipts") && !root.has("documents"))
                root.put("schemaVersion", SCHEMA).put("receipts", JsonList()).put("documents", JsonList())
                if (!root.has("revision")) root.put("revision", 0)
            }
            if (version < 3) root.put("schemaVersion", SCHEMA).put("pendingFiles", JsonList())
            root.put("schemaVersion", SCHEMA)
            validate(root)
            if (root.getJSONObject("metadata").optBoolean("deletionRequested")) {
                try {
                    cleanPending(root)
                    erase(root)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    throw GuestDataDeletionException()
                }
            }
            return LoadedGuestWorkspace(root, migrated = version != SCHEMA.toDouble())
        } finally {
            bytes.fill(0)
        }
    }

    private suspend fun persist(root: JsonRecord) {
        val bytes = root.toString().encodeToByteArray()
        try {
            require(bytes.size <= GUEST_STORE_MAX_BYTES) { "Local portfolio storage is full." }
            storage.write(bytes)
        } finally {
            bytes.fill(0)
        }
    }

    private fun view(root: JsonRecord) =
        GuestPortfolio(
            PortfolioSnapshot(
                root.rows("purchases"),
                shareBalances(root.rows("holdings"), root.getJSONObject("metadata").rows("cashLedger")),
                root.rows("documents"),
            ),
            root.rows("receipts"),
            root.getJSONObject("metadata"),
            root.getInt("revision"),
        )

    private fun upsert(root: JsonRecord, key: String, kind: String, body: JsonRecord, existingId: String?) {
        val rows = root.rows(key)
        require(
            existingId == null ||
                root.getJSONObject("metadata").rows("cashLedger").none {
                    it.text("holdingId") == existingId
                },
        ) {
            "Remove linked transactions before editing this purchase."
        }
        val old = existingId?.let { target ->
            require(validId(target, kind))
            rows.singleOrNull { it.text("id") == target } ?: error("Local record not found.")
        }
        val record =
            JsonRecord(body.toString())
                .put("id", existingId ?: id(kind))
                .put("createdAt", old?.text("createdAt") ?: now())
                .put("updatedAt", now())
        // Editors do not round-trip evidence fields. Keep references when editing financial terms.
        if (!body.has("documentIds") && old?.has("documentIds") == true)
            record.put("documentIds", old.getJSONArray("documentIds"))
        root.put(key, JsonList(rows.filterNot { it.text("id") == existingId } + record))
    }

    private fun remove(root: JsonRecord, key: String, kind: String, id: String) {
        require(validId(id, kind))
        require(root.getJSONObject("metadata").rows("cashLedger").none { it.text("holdingId") == id }) {
            "Remove linked transactions before deleting this purchase."
        }
        val rows = root.rows(key)
        require(rows.any { it.text("id") == id }) { "Local record not found." }
        root.put(key, JsonList(rows.filterNot { it.text("id") == id }))
    }
}
