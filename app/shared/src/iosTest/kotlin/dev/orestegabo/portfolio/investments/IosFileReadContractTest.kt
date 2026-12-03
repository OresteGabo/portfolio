@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.writeToURL

/** Synthetic file handoffs protect stream limits and ownership independently of PDF parsing. */
class IosFileReadContractTest {
    private val manager
        get() = NSFileManager.defaultManager

    private suspend fun withTemporaryFile(block: suspend (NSURL) -> Unit) {
        val directory = NSTemporaryDirectory() + "inzira-read-contract-" + NSUUID().UUIDString
        manager.createDirectoryAtPath(directory, true, null, null)
        try {
            block(NSURL.fileURLWithPath("$directory/synthetic.pdf"))
        } finally {
            manager.removeItemAtPath(directory, null)
        }
    }

    @Test
    fun multipleReadChunksKeepEveryByteAndLeaveTheSourceInPlace() = runTest {
        withTemporaryFile { file ->
            val bytes = ByteArray(8192 * 2 + 37) { (it % 251).toByte() }
            assertTrue(bytes.toData().writeToURL(file, true))
            assertContentEquals(bytes, readIosSharedPdf(file))
            assertTrue(manager.fileExistsAtPath(requireNotNull(file.path)))
        }
    }

    @Test
    fun emptyHandoffIsReturnedForInboxAdmissionWhileUnreadableFilesKeepTheirError() = runTest {
        withTemporaryFile { file ->
            assertTrue(byteArrayOf().toData().writeToURL(file, true))
            // The receiver defers empty-file rejection to the inbox; the picker rejects it locally.
            assertContentEquals(byteArrayOf(), readIosSharedPdf(file))
            manager.removeItemAtURL(file, null)
            val failure = assertFailsWith<IllegalArgumentException> { readIosSharedPdf(file) }
            assertEquals("Could not read the selected PDF.", failure.message)
        }
    }

    @Test
    fun oversizedHandoffFailsWithTheExistingLimitMessageWithoutDeletingTheOriginal() = runTest {
        withTemporaryFile { file ->
            assertTrue(ByteArray(MAX_PDF_BYTES + 1).toData().writeToURL(file, true))
            val failure = assertFailsWith<IllegalArgumentException> { readIosSharedPdf(file) }
            assertEquals("Choose a PDF of up to 10 MB.", failure.message)
            assertTrue(manager.fileExistsAtPath(requireNotNull(file.path)))
        }
    }

    @Test
    fun pickerAndBackupPoliciesKeepTheirOwnLimitsAndEmptySelectionError() = runTest {
        withTemporaryFile { file ->
            assertTrue(byteArrayOf().toData().writeToURL(file, true))
            val empty =
                assertFailsWith<IllegalArgumentException> {
                    readIosDocumentBytes(file, 5, "Synthetic backup limit", "The selected PDF is empty.")
                }
            assertEquals("The selected PDF is empty.", empty.message)
            val bytes = byteArrayOf(1, 2, 3, 4, 5)
            assertTrue(bytes.toData().writeToURL(file, true))
            assertContentEquals(bytes, readIosDocumentBytes(file, 5, "Synthetic backup limit"))
            val oversized =
                assertFailsWith<IllegalArgumentException> {
                    readIosDocumentBytes(file, 4, "Synthetic backup limit")
                }
            assertEquals("Synthetic backup limit", oversized.message)
        }
    }

    @Test
    fun cancellationStillRemovesOnlyTheSystemInboxCopy() = runTest {
        val directory = NSHomeDirectory() + "/Documents/Inbox"
        manager.createDirectoryAtPath(directory, true, null, null)
        val file = NSURL.fileURLWithPath("$directory/${NSUUID().UUIDString}.pdf")
        try {
            assertTrue("synthetic".encodeToByteArray().toData().writeToURL(file, true))
            val result =
                async(start = CoroutineStart.UNDISPATCHED) {
                    // Enter the handoff's synchronous ownership setup, then fail its dispatcher boundary.
                    currentCoroutineContext().cancel(CancellationException("Synthetic cancellation"))
                    readIosSharedPdf(file)
                }
            assertFailsWith<CancellationException> { result.await() }
            assertFalse(manager.fileExistsAtPath(requireNotNull(file.path)))
        } finally {
            manager.removeItemAtURL(file, null)
        }
    }
}
