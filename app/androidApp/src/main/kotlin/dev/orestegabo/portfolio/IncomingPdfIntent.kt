package dev.orestegabo.portfolio

import android.content.Intent
import android.net.Uri
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import dev.orestegabo.portfolio.investments.MAX_PDF_BYTES
import dev.orestegabo.portfolio.investments.NativePdfInbox
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PDF_READ_BUFFER_BYTES = 8192
private const val SHARED_PDF_NAME_LIMIT = 180

/** Copy granted content while the sending app's temporary URI permission is alive. */
internal fun FragmentActivity.receivePdf(intent: Intent) {
    if (intent.action !in listOf(Intent.ACTION_SEND, Intent.ACTION_VIEW)) return
    if (intent.action == Intent.ACTION_VIEW && intent.data?.scheme == "structcapital") return
    val uri = incomingPdfContentUri(intent)
    if (uri == null) {
        NativePdfInbox.reject("Could not open the selected PDF.")
        return
    }
    val delivery =
        intent.getStringExtra("struct.pdf.delivery")
            ?: UUID.randomUUID().toString().also {
                intent.putExtra("struct.pdf.delivery", it)
            }
    lifecycleScope.launch {
        try {
            val bytes =
                withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input -> readIncomingPdfBytes(input) }
                        ?: error("Could not open the selected PDF.")
                }
            val name =
                withContext(Dispatchers.IO) {
                    runCatching {
                        contentResolver
                            .query(
                                uri,
                                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                                null,
                                null,
                                null,
                            )
                            ?.use {
                                if (it.moveToFirst()) it.getString(0).take(SHARED_PDF_NAME_LIMIT) else null
                            }
                    }
                        .getOrNull()
                }
            NativePdfInbox.offer(bytes, delivery, name ?: "Shared PDF", prepareFirst = true)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            NativePdfInbox.reject(incomingPdfFailureMessage(failure.message))
        }
    }
}

/** Admit content URIs; the resolver enforces grants, and action/deep-link routing stays with the Activity. */
internal fun incomingPdfContentUri(intent: Intent): Uri? = runCatching {
    when (intent.action) {
        Intent.ACTION_SEND -> {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        }
        Intent.ACTION_VIEW -> intent.data
        else -> null
    }
}
    .getOrNull()
    ?.takeIf { it.scheme == "content" }

/** Caller owns dispatcher and stream closure. Empty bytes are rejected later by inbox admission. */
internal suspend fun readIncomingPdfBytes(input: InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(PDF_READ_BUFFER_BYTES)
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = input.read(buffer)
        if (count < 0) break
        require(output.size() + count <= MAX_PDF_BYTES) { "Choose a PDF of up to 10 MB." }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

/** Preserve the narrow handoff allowlist; arbitrary provider errors must not reach the user. */
internal fun incomingPdfFailureMessage(message: String?): String =
    when (message) {
        "Choose a PDF of up to 10 MB.",
        "The selected file is not a PDF." -> message
        else -> "Could not open the selected PDF."
    }
