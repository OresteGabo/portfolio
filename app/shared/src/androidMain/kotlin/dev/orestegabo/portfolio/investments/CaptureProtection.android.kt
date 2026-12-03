package dev.orestegabo.portfolio.investments

import android.app.Activity
import android.view.WindowManager

actual val captureProtectionRequiresMaskedNumbers: Boolean
    get() = false
actual val captureProtectionDescription: String
    get() =
        if (ExperimentalCaptureBackdrop.ready) "Masks financial numbers only in screenshots and recordings"
        else "Blocks screenshots and recordings; numbers stay readable"
internal const val SCREEN_CAPTURE_ALLOWED_KEY = "screenCaptureAllowed"

/** Apply before Compose draws any financial content, including on a cold start. */
fun applyInitialCaptureProtection(activity: Activity) {
    // Guard startup until Compose has applied the persisted masking preference.
    // NativePrivacyCover clears this for the foreground after composition.
    activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    // Discard native-renderer scratch copies left by an interrupted process.
    java.io
        .File(activity.cacheDir, "pdf-preview")
        .listFiles()
        ?.filter {
            it.name.startsWith("document-") && it.extension == "pdf"
        }
        ?.forEach { it.delete() }
}
