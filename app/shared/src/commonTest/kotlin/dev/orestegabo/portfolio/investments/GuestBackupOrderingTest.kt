package dev.orestegabo.portfolio.investments

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

/** Synthetic archives protect validation, durable staging and cleanup as separate phases. */
class GuestBackupOrderingTest {
    private val now = "2027-02-01T12:00:00Z"

    private class Disk(private val events: MutableList<String>) : GuestSnapshotStorage {
        var data: ByteArray? = null
        var reads = 0

        override suspend fun read(): ByteArray? {
            reads++
            return data?.copyOf()
        }

        override suspend fun write(bytes: ByteArray) {
            val root = JsonRecord(bytes.decodeToString())
            events += "manifest:${root.getJSONArray("pendingFiles").length()}"
            data = bytes.copyOf()
        }
    }

    private class Documents(private val events: MutableList<String>) : GuestDocumentStorage {
        val saved = mutableMapOf<String, ByteArray>()
        val writeInputs = mutableListOf<ByteArray>()
        var writesBeforeFailure: Int? = null
        var failDeletion = false

        override suspend fun read(id: String): ByteArray? = saved[id]?.copyOf()

        override suspend fun write(id: String, bytes: ByteArray) {
            events += "write:$id"
            writeInputs += bytes
            writesBeforeFailure?.let { remaining ->
                check(remaining > 0) { "Synthetic staging failure" }
                writesBeforeFailure = remaining - 1
            }
            saved[id] = bytes.copyOf()
        }

        override suspend fun delete(id: String) {
            events += "delete:$id"
            check(!failDeletion) { "Synthetic cleanup failure" }
            saved.remove(id)
        }
    }

    private class Fixture(val events: MutableList<String> = mutableListOf()) {
        val disk = Disk(events)
        val files = Documents(events)
    }

    private fun repository(fixture: Fixture): LocalGuestPortfolioRepository =
        LocalGuestPortfolioRepository(
            storage = fixture.disk,
            documentStorage = fixture.files,
            now = { now },
            today = { LocalDate(2027, 2, 1) },
            workDispatcher = Dispatchers.Unconfined,
        )

    private fun pdf(marker: String): ByteArray = "%PDF-1.7\nSynthetic $marker\n%%EOF".encodeToByteArray()

    private suspend fun seed(owner: GuestPortfolioRepository, marker: String): GuestPortfolio =
        owner.importPdf(pdf(marker), "$marker.pdf", "equity", guestShareFixture().put("isin", "SYNTHETIC-$marker"))

    private suspend fun archiveWithTwoFiles(): ByteArray {
        val source = repository(Fixture())
        seed(source, "first")
        seed(source, "second")
        return source.exportBackup()
    }

    @Test
    fun invalidArchiveVersionIsRejectedBeforeReadingOrWritingTheCurrentWorkspace() = runTest {
        val destination = Fixture()
        val owner = repository(destination)
        seed(owner, "current")
        val before = requireNotNull(destination.disk.data).copyOf()
        val reads = destination.disk.reads
        destination.events.clear()
        val archive = JsonRecord(archiveWithTwoFiles().decodeToString()).put("version", 99)
        val invalid = archive.toString().encodeToByteArray()
        val originalInput = invalid.copyOf()

        assertFailsWith<IllegalArgumentException> { owner.restoreBackup(invalid) }

        assertContentEquals(originalInput, invalid)
        assertContentEquals(before, destination.disk.data)
        assertEquals(reads, destination.disk.reads)
        assertTrue(destination.events.isEmpty())
    }

    @Test
    fun corruptedLaterFileDoesNotReadOrReplaceTheCurrentWorkspace() = runTest {
        val destination = Fixture()
        val owner = repository(destination)
        seed(owner, "current")
        val before = requireNotNull(destination.disk.data).copyOf()
        val reads = destination.disk.reads
        destination.events.clear()
        val archive = JsonRecord(archiveWithTwoFiles().decodeToString())
        val files = archive.rows("files")
        files.last().put("content", Base64.encode(pdf("different-digest")))
        archive.put("files", JsonList(files))

        val failure =
            assertFailsWith<IllegalArgumentException> {
                owner.restoreBackup(archive.toString().encodeToByteArray())
            }

        assertEquals("Backup PDF integrity check failed.", failure.message)
        assertContentEquals(before, destination.disk.data)
        assertEquals(reads, destination.disk.reads)
        assertTrue(destination.events.isEmpty())
    }

    @Test
    fun multipleDocumentReferencesCanShareOneStoredBlobWithoutDuplicatingIt() = runTest {
        val source = repository(Fixture())
        seed(source, "shared")
        val archive = JsonRecord(source.exportBackup().decodeToString())
        val workspace = archive.getJSONObject("workspace")
        val originalDocument = workspace.rows("documents").single()
        val secondDocument = JsonRecord(originalDocument.toString()).put("id", "guest:document:second")
        workspace.put("documents", JsonList(listOf(originalDocument, secondDocument)))
        archive.put("workspace", workspace)
        val destination = Fixture()
        val owner = repository(destination)

        val restored = owner.restoreBackup(archive.toString().encodeToByteArray())

        assertEquals(2, restored.portfolio.documents.size)
        assertEquals(1, restored.portfolio.documents.map { it.text("localFileId") }.distinct().size)
        assertEquals(1, destination.files.saved.size)
        assertEquals(1, destination.files.writeInputs.size)
        assertTrue(destination.files.writeInputs.single().all { it == 0.toByte() })
        assertEquals(1, JsonRecord(owner.exportBackup().decodeToString()).rows("files").size)
    }

    @Test
    fun stagingFailureCleansNewFilesAndPreservesCurrentRecordsAndOriginalFiles() = runTest {
        val destination = Fixture()
        val owner = repository(destination)
        val current = seed(owner, "current")
        val oldFileId = current.portfolio.documents.single().text("localFileId")
        val before = requireNotNull(destination.disk.data).copyOf()
        destination.events.clear()
        destination.files.writeInputs.clear()
        destination.files.writesBeforeFailure = 1

        assertFailsWith<IllegalStateException> { owner.restoreBackup(archiveWithTwoFiles()) }

        assertContentEquals(before, destination.disk.data)
        assertEquals(setOf(oldFileId), destination.files.saved.keys)
        assertEquals("manifest:2", destination.events.first())
        assertEquals("manifest:0", destination.events.last())
        assertEquals(2, destination.events.count { it.startsWith("write:") })
        assertEquals(2, destination.events.count { it.startsWith("delete:") })
        assertTrue(destination.events.none { it == "delete:$oldFileId" })
        assertTrue(destination.files.writeInputs.all { bytes -> bytes.all { it == 0.toByte() } })
    }

    @Test
    fun committedRestoreRemainsSuccessfulWhenOldFileCleanupMustRetryOnLoad() = runTest {
        val destination = Fixture()
        val owner = repository(destination)
        val old = seed(owner, "current")
        val oldFileId = old.portfolio.documents.single().text("localFileId")
        destination.files.failDeletion = true
        destination.files.writeInputs.clear()

        val restored = owner.restoreBackup(archiveWithTwoFiles())

        assertEquals(2, restored.portfolio.holdings.size)
        assertEquals(
            1,
            JsonRecord(requireNotNull(destination.disk.data).decodeToString()).getJSONArray("pendingFiles").length(),
        )
        assertTrue(oldFileId in destination.files.saved)
        assertTrue(destination.files.writeInputs.all { bytes -> bytes.all { it == 0.toByte() } })
        destination.files.failDeletion = false
        assertEquals(2, owner.load().portfolio.holdings.size)
        assertEquals(
            0,
            JsonRecord(requireNotNull(destination.disk.data).decodeToString()).getJSONArray("pendingFiles").length(),
        )
        assertEquals(2, destination.files.saved.size)
        assertTrue(oldFileId !in destination.files.saved)
    }
}
