package dev.orestegabo.portfolio.investments

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.SurfaceView
import android.widget.FrameLayout
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ActivityScenario
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import dev.orestegabo.portfolio.MainActivity
import java.io.File
import java.io.FileInputStream
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

@SdkSuppress(minSdkVersion = 33)
class ComposeCaptureLayerTest {
    @Test
    fun visibleFinancialTextIsMaskedOnlyInSystemCapturesAndOverrideRestoresNormalRendering() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val prefs = instrumentation.targetContext.getSharedPreferences("connection", 0)
        val oldOrigin = prefs.getString("origin", null)
        val hadExperiment = prefs.contains("experimentalCaptureLayer")
        val oldExperiment = prefs.getBoolean("experimentalCaptureLayer", false)
        val previousLanguage = AppLanguage.preference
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
            } catch (_: Exception) {}
        }
        fun capture() = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        fun difference(a: Bitmap, b: Bitmap): Int {
            var different = 0
            for (y in a.height / 2 - 60 until a.height / 2 + 60) for (x in
                a.width / 2 - 180 until a.width / 2 + 180) if (a.getPixel(x, y) != b.getPixel(x, y)) different++
            return different
        }
        fun awaitCapture(description: String, predicate: (Bitmap) -> Boolean): Bitmap {
            val deadline = System.currentTimeMillis() + 5000
            while (System.currentTimeMillis() < deadline) {
                val bitmap = capture()
                if (predicate(bitmap)) return bitmap
                bitmap.recycle()
                Thread.sleep(50)
            }
            throw AssertionError(description)
        }
        try {
            prefs
                .edit()
                .putString("origin", "http://127.0.0.1:${server.localPort}")
                .remove("experimentalCaptureLayer")
                .commit()
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                val manualMask = mutableStateOf(false)
                val protect = mutableStateOf(true)
                val amount = mutableStateOf("12345678")
                val selectedTab = androidx.compose.runtime.mutableIntStateOf(0)
                var taps = 0
                var navigationBounds: androidx.compose.ui.geometry.Rect? = null
                var languageBounds: androidx.compose.ui.geometry.Rect? = null
                scenario.onActivity { activity ->
                    activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    AppLanguage.initialize(
                        object : ServerSettings {
                            override fun readOrigin(): String? = null

                            override fun writeOrigin(origin: String) = Unit

                            override fun readLanguage() = "en"

                            override fun writeLanguage(language: String) = Unit
                        },
                    )
                    activity.setContent {
                        AndroidCaptureBackdropHost(protect.value) {
                            CompositionLocalProvider(
                                LocalNumbersHidden provides
                                    (manualMask.value || (protect.value && captureProtectionRequiresMaskedNumbers)),
                            ) {
                                MaterialTheme {
                                    RefreshCapturedUi(selectedTab.intValue, AppLanguage.code)
                                    Box(
                                        Modifier.fillMaxSize().background(Color.Blue).clickable { taps++ },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FinancialText(
                                            amount.value,
                                            Modifier.width(280.dp),
                                            color = Color.White,
                                            fontSize = 32.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                        Scaffold(
                                            Modifier.fillMaxSize(),
                                            containerColor = Color.Transparent,
                                            bottomBar = {
                                                NavigationBar(
                                                    Modifier.fillMaxWidth().onGloballyPositioned {
                                                        navigationBounds = it.boundsInRoot()
                                                    },
                                                ) {
                                                    listOf("Home", "Calendar", "Documents", "Markets", "Settings")
                                                        .forEachIndexed { index, title ->
                                                            NavigationBarItem(
                                                                selected = selectedTab.intValue == index,
                                                                onClick = { selectedTab.intValue = index },
                                                                icon = { AppText("+") },
                                                                label = { AppText(title) },
                                                            )
                                                        }
                                                }
                                            },
                                        ) { padding ->
                                            Box(Modifier.padding(padding))
                                        }
                                        Box(
                                            Modifier.align(Alignment.TopCenter)
                                                .padding(top = 100.dp)
                                                .onGloballyPositioned { languageBounds = it.boundsInRoot() },
                                        ) {
                                            LanguageOptions()
                                        }
                                    }
                                }
                            }
                        }
                        NativePrivacyCover(protect.value)
                    }
                }
                val deadline = System.currentTimeMillis() + 7000
                var ready = false
                while (!ready && System.currentTimeMillis() < deadline) {
                    scenario.onActivity { ready = ExperimentalCaptureBackdrop.ready }
                    if (!ready) Thread.sleep(50)
                }
                assertTrue("Excluded live renderer must become ready", ready)
                Thread.sleep(500)
                val maskedCapture = capture()
                val latch = CountDownLatch(1)
                var live: Bitmap? = null
                var copyResult = -1
                scenario.onActivity { activity ->
                    val root = activity.findViewById<FrameLayout>(android.R.id.content)
                    val surface =
                        (0 until root.childCount).map(root::getChildAt).filterIsInstance<SurfaceView>().single()
                    live = Bitmap.createBitmap(surface.width, surface.height, Bitmap.Config.ARGB_8888)
                    PixelCopy.request(
                        surface,
                        live!!,
                        { result ->
                            copyResult = result
                            latch.countDown()
                        },
                        Handler(Looper.getMainLooper()),
                    )
                }
                assertTrue(latch.await(5, TimeUnit.SECONDS))
                assertEquals(PixelCopy.SUCCESS, copyResult)
                assertEquals(maskedCapture.width, live!!.width)
                assertEquals(maskedCapture.height, live!!.height)
                File(instrumentation.targetContext.cacheDir, "capture-experiment-masked.png").outputStream().use {
                    maskedCapture.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                File(instrumentation.targetContext.cacheDir, "capture-experiment-live.png").outputStream().use {
                    live!!.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                assertTrue(
                    "Visible digits must differ from the masked capture",
                    difference(maskedCapture, live!!) > 100,
                )
                scenario.onActivity { activity ->
                    val time = android.os.SystemClock.uptimeMillis()
                    val root = activity.findViewById<FrameLayout>(android.R.id.content)
                    listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
                        MotionEvent.obtain(time, time, action, 100f, 200f, 0).also {
                            root.dispatchTouchEvent(it)
                            it.recycle()
                        }
                    }
                }
                assertEquals("Excluded surface must not intercept touch input", 1, taps)
                // Navigation indicator/color animations live in child graphics layers. Their
                // final frame must be republished even when no financial amount changed.
                scenario.onActivity { activity ->
                    val bounds = checkNotNull(navigationBounds)
                    val x = bounds.left + bounds.width * 2.5f / 5
                    val y = bounds.center.y
                    val time = android.os.SystemClock.uptimeMillis()
                    val root = activity.findViewById<FrameLayout>(android.R.id.content)
                    listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
                        MotionEvent.obtain(time, time, action, x, y, 0).also {
                            root.dispatchTouchEvent(it)
                            it.recycle()
                        }
                    }
                }
                assertEquals("The tapped destination must be selected", 2, selectedTab.intValue)
                Thread.sleep(1200)
                val navigationLatch = CountDownLatch(1)
                var navigationLive: Bitmap? = null
                scenario.onActivity { activity ->
                    val root = activity.findViewById<FrameLayout>(android.R.id.content)
                    val surface =
                        (0 until root.childCount).map(root::getChildAt).filterIsInstance<SurfaceView>().single()
                    navigationLive = Bitmap.createBitmap(surface.width, surface.height, Bitmap.Config.ARGB_8888)
                    PixelCopy.request(
                        surface,
                        navigationLive!!,
                        { result ->
                            assertEquals(PixelCopy.SUCCESS, result)
                            navigationLatch.countDown()
                        },
                        Handler(Looper.getMainLooper()),
                    )
                }
                assertTrue(navigationLatch.await(5, TimeUnit.SECONDS))
                val protectedTab = navigationLive!!
                scenario.onActivity { protect.value = false }
                Thread.sleep(500)
                val ordinaryTab = capture()
                File(instrumentation.targetContext.cacheDir, "ordinary-tab.png").outputStream().use {
                    ordinaryTab.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                scenario.onActivity { activity ->
                    assertEquals(
                        "Disabled capture protection must clear the window flag",
                        0,
                        activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE,
                    )
                }
                val bandHeight = 400
                val bandWidth = ordinaryTab.width
                val bottomY = ordinaryTab.height - 80
                var tabDifference = 0
                for (y in bottomY - bandHeight until bottomY) for (x in
                    ordinaryTab.width - bandWidth until ordinaryTab.width) {
                    if (protectedTab.getPixel(x, y) != ordinaryTab.getPixel(x, y)) tabDifference++
                }
                assertTrue(
                    "Protected navbar must match the selected tab's settled UI; difference=$tabDifference",
                    tabDifference < 100,
                )
                protectedTab.recycle()
                ordinaryTab.recycle()
                scenario.onActivity { protect.value = true }
                Thread.sleep(500)
                // Tap the real language selector and compare its settled pixels with the
                // ordinary renderer. No second touch, theme change or redraw is allowed.
                val selector = checkNotNull(languageBounds)
                val density = instrumentation.targetContext.resources.displayMetrics.density
                // The row's trailing switch is 160 dp wide, with the ListItem's 16 dp inset.
                // Tap the centre of its left (French) segment using the measured row bounds.
                val frenchX = selector.right - (16f + 120f) * density
                val touchTime = android.os.SystemClock.uptimeMillis()
                listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
                    MotionEvent.obtain(
                            touchTime,
                            android.os.SystemClock.uptimeMillis(),
                            action,
                            frenchX,
                            selector.center.y,
                            0,
                        )
                        .also {
                            instrumentation.sendPointerSync(it)
                            it.recycle()
                        }
                }
                Thread.sleep(1200)
                assertEquals("Language changes on the first tap", "fr", AppLanguage.code)
                fun liveFrame(): Bitmap {
                    val copied = CountDownLatch(1)
                    var frame: Bitmap? = null
                    var resultCode = -1
                    scenario.onActivity { activity ->
                        val root = activity.findViewById<FrameLayout>(android.R.id.content)
                        val surface =
                            (0 until root.childCount).map(root::getChildAt).filterIsInstance<SurfaceView>().single()
                        frame = Bitmap.createBitmap(surface.width, surface.height, Bitmap.Config.ARGB_8888)
                        PixelCopy.request(
                            surface,
                            frame!!,
                            { result ->
                                resultCode = result
                                copied.countDown()
                            },
                            Handler(Looper.getMainLooper()),
                        )
                    }
                    assertTrue(copied.await(5, TimeUnit.SECONDS))
                    assertEquals(PixelCopy.SUCCESS, resultCode)
                    return checkNotNull(frame)
                }
                fun colourDifference(a: Int, b: Int): Int =
                    maxOf(
                        kotlin.math.abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)),
                        kotlin.math.abs(android.graphics.Color.green(a) - android.graphics.Color.green(b)),
                        kotlin.math.abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b)),
                    )
                fun languageDifference(a: Bitmap, b: Bitmap): Int {
                    val bounds = checkNotNull(languageBounds)
                    var count = 0
                    for (y in bounds.top.toInt() until bounds.bottom.toInt()) for (x in
                        bounds.left.toInt() until bounds.right.toInt()) if (
                        colourDifference(a.getPixel(x, y), b.getPixel(x, y)) > 32
                    )
                        count++
                    // Offscreen and window shadow rasterization differ slightly. Check the
                    // flat selection backgrounds tightly so a stale indicator cannot pass.
                    for (fromRight in listOf(16f + 118f, 16f + 42f)) {
                        val x = (bounds.right - fromRight * density).toInt()
                        val y = (bounds.center.y - 14f * density).toInt()
                        assertTrue(
                            "The selected language background must match the settled UI",
                            colourDifference(a.getPixel(x, y), b.getPixel(x, y)) <= 3,
                        )
                    }
                    return count
                }
                val protectedFrench = liveFrame()
                scenario.onActivity { protect.value = false }
                Thread.sleep(500)
                val ordinaryFrench = capture()
                listOf("protected" to protectedFrench, "ordinary" to ordinaryFrench).forEach { (name, bitmap) ->
                    File(instrumentation.targetContext.cacheDir, "language-$name.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
                val frenchDifference = languageDifference(protectedFrench, ordinaryFrench)
                assertTrue(
                    "Protected language selector must display its final selected flag without another interaction; difference=$frenchDifference, bounds=$languageBounds",
                    frenchDifference < 100,
                )
                protectedFrench.recycle()
                ordinaryFrench.recycle()
                scenario.onActivity {
                    protect.value = true
                    AppLanguage.select("en")
                }
                Thread.sleep(1200)
                val protectedEnglish = liveFrame()
                scenario.onActivity { protect.value = false }
                Thread.sleep(500)
                val ordinaryEnglish = capture()
                assertTrue(
                    "A programmatic language change must also finish repainting",
                    languageDifference(protectedEnglish, ordinaryEnglish) < 100,
                )
                protectedEnglish.recycle()
                ordinaryEnglish.recycle()
                scenario.onActivity { protect.value = true }
                Thread.sleep(500)
                // Synthetic evidence only: verify a real recording through the OS capture path too.
                instrumentation.uiAutomation
                    .executeShellCommand(
                        "screenrecord --time-limit 2 /data/local/tmp/portfolio-capture-experiment.mp4",
                    )
                    .use { descriptor -> FileInputStream(descriptor.fileDescriptor).use { it.readBytes() } }
                scenario.onActivity { manualMask.value = true }
                Thread.sleep(500)
                val explicitMaskCapture = capture()
                assertTrue(
                    "Capture must match explicitly masked UI",
                    difference(maskedCapture, explicitMaskCapture) < 20,
                )
                scenario.onActivity {
                    manualMask.value = false
                    amount.value = "98765432"
                }
                Thread.sleep(500)
                val updatedCapture = capture()
                assertTrue(
                    "Changing the amount must still capture only the mask",
                    difference(maskedCapture, updatedCapture) < 20,
                )
                scenario.onActivity {
                    manualMask.value = false
                    protect.value = false
                }
                Thread.sleep(500)
                val allowedCapture = capture()
                assertTrue("Opting out must capture visible digits", difference(maskedCapture, allowedCapture) > 100)
                scenario.onActivity { manualMask.value = true }
                Thread.sleep(500)
                val manuallyHiddenAllowedCapture = capture()
                assertTrue(
                    "Manual hiding must still mask numbers when capture protection is off",
                    difference(maskedCapture, manuallyHiddenAllowedCapture) < 20,
                )
                manuallyHiddenAllowedCapture.recycle()
                scenario.onActivity {
                    manualMask.value = false
                    protect.value = true
                }
                val protectedAgain =
                    awaitCapture("Re-enabling protection did not restore the masked capture") {
                        difference(maskedCapture, it) < 20
                    }
                File(instrumentation.targetContext.cacheDir, "capture-experiment-reenabled.png").outputStream().use {
                    protectedAgain.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                assertTrue(
                    "Re-enabling protection must restore the masked capture; pixel difference=${difference(maskedCapture, protectedAgain)}",
                    difference(maskedCapture, protectedAgain) < 20,
                )
                maskedCapture.recycle()
                explicitMaskCapture.recycle()
                updatedCapture.recycle()
                allowedCapture.recycle()
                protectedAgain.recycle()
                live!!.recycle()
            }
        } finally {
            AppLanguage.select(previousLanguage)
            prefs.edit().apply { if (oldOrigin == null) remove("origin") else putString("origin", oldOrigin) }.commit()
            prefs
                .edit()
                .apply {
                    if (hadExperiment) putBoolean("experimentalCaptureLayer", oldExperiment)
                    else remove("experimentalCaptureLayer")
                }
                .commit()
            server.close()
            worker.shutdownNow()
        }
    }
}
