package dev.orestegabo.portfolio

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import dev.orestegabo.portfolio.investments.MAX_PDF_BYTES
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** Synthetic intent/stream contracts; no Activity, provider, account or real document is required. */
class IncomingPdfContractTest {
    private val first = Uri.parse("content://synthetic.example/first.pdf")
    private val second = Uri.parse("content://synthetic.example/second.pdf")

    @Test
    fun shareUsesItsStreamBeforeClipDataAndViewUsesItsData() {
        val share =
            Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_STREAM, first)
                clipData = ClipData.newRawUri("Synthetic", second)
            }
        assertEquals(first, incomingPdfContentUri(share))
        share.removeExtra(Intent.EXTRA_STREAM)
        assertEquals(second, incomingPdfContentUri(share))
        assertEquals(first, incomingPdfContentUri(Intent(Intent.ACTION_VIEW, first)))
    }

    @Test
    fun missingUnsupportedAndNonContentUrisDoNotBecomeHandoffs() {
        assertNull(incomingPdfContentUri(Intent(Intent.ACTION_SEND)))
        assertNull(incomingPdfContentUri(Intent(Intent.ACTION_EDIT, first)))
        for (text in listOf("https://example.invalid/a.pdf", "file:///synthetic.pdf", "CONTENT://synthetic/a.pdf")) {
            assertNull(text, incomingPdfContentUri(Intent(Intent.ACTION_VIEW, Uri.parse(text))))
        }
        // An invalid stream does not fall back to a different file in ClipData.
        val share =
            Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_STREAM, Uri.parse("file:///synthetic.pdf"))
                clipData = ClipData.newRawUri("Synthetic", first)
            }
        assertNull(incomingPdfContentUri(share))
    }

    @Test
    fun bufferedBytesAreExactAndTheCallerRetainsStreamOwnership() = runBlocking {
        val bytes = ByteArray(8192 * 2 + 19) { (it % 251).toByte() }
        var closed = false
        val stream =
            object : ByteArrayInputStream(bytes) {
                override fun close() {
                    closed = true
                    super.close()
                }
            }
        try {
            assertArrayEquals(bytes, readIncomingPdfBytes(stream))
            assertFalse(closed)
            assertArrayEquals(byteArrayOf(), readIncomingPdfBytes(ByteArrayInputStream(byteArrayOf())))
        } finally {
            stream.close()
        }
        assertTrue(closed)
    }

    @Test
    fun theByteLimitIsInclusiveAndOverLimitErrorsKeepTheirMessage() = runBlocking {
        fun stream(size: Int) =
            object : InputStream() {
                var remaining = size

                override fun read(): Int = error("Use buffered reading")

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    if (remaining == 0) return -1
                    val count = minOf(length, remaining)
                    buffer.fill(7, offset, offset + count)
                    remaining -= count
                    return count
                }
            }
        assertEquals(MAX_PDF_BYTES, readIncomingPdfBytes(stream(MAX_PDF_BYTES)).size)
        try {
            readIncomingPdfBytes(stream(MAX_PDF_BYTES + 1))
            fail("Expected byte-limit rejection")
        } catch (failure: IllegalArgumentException) {
            assertEquals("Choose a PDF of up to 10 MB.", failure.message)
        }
    }

    @Test
    fun readFailuresAndCancellationKeepTheirIdentity() = runBlocking {
        val failure = IOException("Synthetic provider failure")
        try {
            readIncomingPdfBytes(
                object : InputStream() {
                    override fun read(): Int = throw failure
                },
            )
            fail("Expected provider failure")
        } catch (caught: IOException) {
            assertSame(failure, caught)
        }
        var reads = 0
        val job = launch {
            val context = currentCoroutineContext()
            try {
                readIncomingPdfBytes(
                    object : InputStream() {
                        override fun read(): Int = error("Use buffered reading")

                        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                            reads++
                            requireNotNull(context[kotlinx.coroutines.Job]).cancel()
                            buffer[offset] = 1
                            return 1
                        }
                    },
                )
                fail("Expected cancellation")
            } catch (_: CancellationException) {
                // Cancellation is not converted into an unreadable/empty PDF.
            }
        }
        job.join()
        assertEquals(1, reads)
    }

    @Test
    fun onlyExistingSafeHandoffMessagesAreExposed() {
        for (message in listOf("Choose a PDF of up to 10 MB.", "The selected file is not a PDF.")) {
            assertEquals(message, incomingPdfFailureMessage(message))
        }
        for (message in listOf(null, "", "Sensitive provider path /synthetic/private")) {
            assertEquals("Could not open the selected PDF.", incomingPdfFailureMessage(message))
        }
    }
}
