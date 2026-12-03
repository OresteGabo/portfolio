@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.orestegabo.portfolio.investments

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import platform.Foundation.NSFileManager
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID

/** Open In uses a system-provided local URL; never fetch arbitrary remote URLs. */
object IosPdfReceiver {
    /** A share extension's private staged file is removed only after it reaches the normal inbox. */
    fun receiveQueued(url: String, deliveryId: String, fileName: String, completed: (Boolean) -> Unit) {
        val file = NSURL.URLWithString(url)
        if (file == null || !file.fileURL) {
            completed(true)
            return
        }
        scope.launch {
            var remove = false
            try {
                val bytes = readIosSharedPdf(file)
                remove = NativePdfInbox.offer(bytes, deliveryId, fileName)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                NativePdfInbox.reject(userErrorMessage(failure, "Could not open the selected PDF."))
                remove = true
            } finally {
                completed(remove)
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun receive(url: String) {
        val file = NSURL.URLWithString(url)
        if (file == null || !file.fileURL) {
            NativePdfInbox.reject("Could not open the selected PDF.")
            return
        }
        scope.launch {
            try {
                NativePdfInbox.offer(
                    readIosSharedPdf(file),
                    NSUUID().UUIDString,
                    file.lastPathComponent ?: "Shared PDF",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                NativePdfInbox.reject(userErrorMessage(failure, "Could not open the selected PDF."))
            }
        }
    }
}

internal suspend fun readIosSharedPdf(file: NSURL): ByteArray {
    require(file.fileURL) { "Could not open the selected PDF." }
    val access = file.startAccessingSecurityScopedResource()
    try {
        return readIosDocumentBytes(file, MAX_PDF_BYTES, "Choose a PDF of up to 10 MB.")
    } finally {
        if (access) file.stopAccessingSecurityScopedResource()
        // Delete only the system's copy in our own Inbox, never the sender's original.
        val inbox = NSHomeDirectory() + "/Documents/Inbox/"
        val path = file.path.orEmpty()
        val leaf = path.removePrefix(inbox)
        if (path.startsWith(inbox) && leaf.isNotEmpty() && leaf !in setOf(".", "..") && '/' !in leaf) {
            NSFileManager.defaultManager.removeItemAtURL(file, error = null)
        }
    }
}
