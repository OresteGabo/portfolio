package dev.orestegabo.portfolio.investments

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.children
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.orestegabo.portfolio.MainActivity
import java.net.ServerSocket
import java.util.concurrent.Executors
import org.junit.Assert.*
import org.junit.Test

class CaptureProtectionTest {
    @Test
    fun secureWindowBlocksCapturesWithoutForcingNumbersHidden() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val prefs = instrumentation.targetContext.getSharedPreferences("connection", 0)
        val oldOrigin = prefs.getString("origin", null)
        val oldCapture =
            if (prefs.contains("screenCaptureAllowed")) prefs.getBoolean("screenCaptureAllowed", false) else null
        val server = ServerSocket(0)
        val worker = Executors.newSingleThreadExecutor()
        worker.submit {
            while (!server.isClosed) try {
                server.accept().use { client ->
                    val reader = client.getInputStream().bufferedReader()
                    while (!reader.readLine().isNullOrEmpty()) {}
                    val body = "{\"authenticated\":false}"
                    client
                        .getOutputStream()
                        .write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body")
                                .toByteArray(),
                        )
                }
            } catch (_: Exception) {
                if (!server.isClosed) throw AssertionError("Synthetic API failed")
            }
        }
        fun awaitFlag(scenario: ActivityScenario<MainActivity>, secure: Boolean) {
            val deadline = System.currentTimeMillis() + 5000
            while (System.currentTimeMillis() < deadline) {
                var actual = !secure
                scenario.onActivity {
                    actual = it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
                }
                if (actual == secure) return
                Thread.sleep(30)
            }
            fail("Window capture flag did not become $secure")
        }
        fun awaitTestPixels(visible: Boolean) {
            val deadline = System.currentTimeMillis() + 5000
            while (System.currentTimeMillis() < deadline) {
                val screenshot = instrumentation.uiAutomation.takeScreenshot()
                val pixel = screenshot?.let { it.getPixel(it.width / 2, it.height / 2) }
                screenshot?.recycle()
                if ((pixel == Color.MAGENTA) == visible) return
                Thread.sleep(60)
            }
            fail("Synthetic app pixels should be visible in system screenshots only when captures are allowed")
        }
        fun awaitLiveAmount(scenario: ActivityScenario<MainActivity>, amount: String) {
            val deadline = System.currentTimeMillis() + 5000
            while (System.currentTimeMillis() < deadline) {
                var visible = false
                scenario.onActivity { visible = it.window.decorView.hasComposeText(amount) }
                if (visible) return
                Thread.sleep(30)
            }
            fail("Capture protection should preserve the live financial amount in Compose semantics")
        }
        try {
            assertTrue(
                prefs
                    .edit()
                    .putString("origin", "http://127.0.0.1:${server.localPort}")
                    .remove("screenCaptureAllowed")
                    .commit(),
            )
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                awaitFlag(scenario, true)
                val protect = mutableStateOf(true)
                val document = mutableStateOf(false)
                val amount = "RWF 190,287"
                scenario.onActivity { activity ->
                    activity.window.decorView.setBackgroundColor(Color.MAGENTA)
                    activity.findViewById<View>(android.R.id.content).setBackgroundColor(Color.MAGENTA)
                    activity.setContent {
                        NativePrivacyCover(protectCaptures = protect.value, protectDocument = document.value)
                        CompositionLocalProvider(
                            LocalNumbersHidden provides (protect.value && captureProtectionRequiresMaskedNumbers),
                        ) {
                            FinancialText(amount)
                        }
                    }
                }
                awaitFlag(scenario, true)
                assertFalse(captureProtectionRequiresMaskedNumbers)
                // Inspect the app's semantics directly. A system dialog can own the active accessibility window.
                awaitLiveAmount(scenario, amount)
                scenario.onActivity { protect.value = false }
                awaitFlag(scenario, false)
                awaitTestPixels(visible = true)
                scenario.moveToState(Lifecycle.State.CREATED)
                awaitFlag(scenario, true)
                scenario.moveToState(Lifecycle.State.RESUMED)
                awaitFlag(scenario, false)
                scenario.onActivity { protect.value = true }
                awaitFlag(scenario, true)
                awaitTestPixels(visible = false)
                scenario.onActivity { document.value = true }
                awaitFlag(scenario, true)
                awaitTestPixels(visible = false)
                scenario.onActivity { protect.value = false }
                awaitFlag(scenario, false)
                awaitTestPixels(visible = true)
                scenario.onActivity { protect.value = true }
                awaitFlag(scenario, true)
                scenario.onActivity { document.value = false }
                awaitFlag(scenario, true)
                awaitTestPixels(visible = false)
            }
            // A saved Settings override applies on a new Activity, rather than requiring another toggle.
            assertTrue(prefs.edit().putBoolean("screenCaptureAllowed", true).commit())
            ActivityScenario.launch(MainActivity::class.java).use { awaitFlag(it, false) }
        } finally {
            val edit = prefs.edit()
            if (oldOrigin == null) edit.remove("origin") else edit.putString("origin", oldOrigin)
            if (oldCapture == null) edit.remove("screenCaptureAllowed")
            else edit.putBoolean("screenCaptureAllowed", oldCapture)
            edit.commit()
            server.close()
            worker.shutdownNow()
        }
    }
}

private fun View.hasComposeText(text: String): Boolean =
    when (this) {
        is ViewRootForTest -> semanticsOwner.unmergedRootSemanticsNode.hasText(text)
        is ViewGroup -> children.any { it.hasComposeText(text) }
        else -> false
    }

private fun SemanticsNode.hasText(text: String): Boolean =
    config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true || children.any { it.hasText(text) }
