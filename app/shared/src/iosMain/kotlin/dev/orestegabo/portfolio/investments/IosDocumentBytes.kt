@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.orestegabo.portfolio.investments

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import platform.Foundation.NSInputStream
import platform.Foundation.NSURL

private const val IOS_DOCUMENT_READ_BUFFER_BYTES = 8192

/**
 * Owns only the bounded stream and its background work. Callers retain security-scope and file ownership. The picker
 * supplies an empty-file error; handoff defers that validation to inbox admission.
 */
internal suspend fun readIosDocumentBytes(
    file: NSURL,
    maxBytes: Int,
    oversizeMessage: String,
    emptyFileMessage: String? = null,
): ByteArray =
    withContext(Dispatchers.Default) {
        val stream = NSInputStream(uRL = file)
        stream.open()
        try {
            val chunks = mutableListOf<ByteArray>()
            var total = 0
            val buffer = ByteArray(IOS_DOCUMENT_READ_BUFFER_BYTES)
            while (true) {
                ensureActive()
                val count =
                    buffer
                        .usePinned {
                            stream.read(it.addressOf(0).reinterpret(), maxLength = buffer.size.toULong())
                        }
                        .toInt()
                require(count >= 0) { "Could not read the selected PDF." }
                if (count == 0) break
                total += count
                require(total <= maxBytes) { oversizeMessage }
                chunks += buffer.copyOf(count)
            }
            if (emptyFileMessage != null) {
                require(total > 0) { emptyFileMessage }
            }
            ByteArray(total).also { output ->
                var offset = 0
                for (chunk in chunks) {
                    chunk.copyInto(output, offset)
                    offset += chunk.size
                }
            }
        } finally {
            stream.close()
        }
    }
