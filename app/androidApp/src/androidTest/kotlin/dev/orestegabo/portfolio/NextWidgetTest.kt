package dev.orestegabo.portfolio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NextWidgetTest {
    private val today = LocalDate.parse("2026-11-12")

    @Test
    fun bothProviderVariantsRefreshThroughFrameworkCallbacks() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val before = NextWidgetStore.snapshot(context).toString()
        val manager = AppWidgetManager.getInstance(context)
        instrumentation.runOnMainSync {
            for (provider in listOf(NextSmallWidget(), NextMediumWidget())) {
                provider.onUpdate(context, manager, intArrayOf())
                provider.onAppWidgetOptionsChanged(context, manager, -1, android.os.Bundle())
            }
        }
        assertEquals(before, NextWidgetStore.snapshot(context).toString())
    }

    private fun issue(id: String, open: String, close: String, form: Boolean = false) =
        JSONObject()
            .put("id", id)
            .put("title", "Public Treasury bond")
            .put("open", open)
            .put("close", close)
            .put("form", form)

    @Test
    fun activeWindowWinsAndExpiresAfterRwandaClosingDay() {
        val snapshot =
            JSONObject()
                .put(
                    "issues",
                    JSONArray(
                        listOf(
                            issue("old", "2026-10-01", "2026-10-05"),
                            issue("active", "2026-11-10", "2026-11-12"),
                            issue("future", "2026-12-14", "2026-12-16", true),
                        ),
                    ),
                )
                .put("payments", JSONArray().put(JSONObject().put("date", "2026-11-12").put("kind", "coupon")))
        val events = nextWidgetEvents(snapshot, today, false)
        assertEquals("issue:active", events.first().key)
        assertEquals("Closing today", events.first().status)
        assertEquals("Coupon payment", events[1].title)
        val tomorrow = nextWidgetEvents(snapshot, today.plusDays(1), false)
        assertEquals("issue:future", tomorrow.first().key)
        assertEquals("Next subscription", tomorrow.first().status) // December form isn't available in November.
        assertEquals("Form available", nextWidgetEvents(snapshot, LocalDate.parse("2026-12-01"), false).first().status)
    }

    @Test
    fun nearestPaymentBeatsDistantWindowAndMalformedDatesAreIgnored() {
        val snapshot =
            JSONObject()
                .put(
                    "issues",
                    JSONArray(
                        listOf(
                            issue("future", "2026-12-14", "2026-12-16"),
                            issue("broken", "invalid", "2026-11-20"),
                        ),
                    ),
                )
                .put("payments", JSONArray().put(JSONObject().put("date", "2026-11-15").put("kind", "maturity")))
        val events = nextWidgetEvents(snapshot, today, true)
        assertEquals("Remboursement du capital", events.first().title)
        assertEquals(2, events.size)
    }

    @Test
    fun bothSizesInflateAndClearingTheCacheRemovesPreviousEvents() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val before = context.getSharedPreferences("portfolio.next-widget", 0).all
        try {
            val day = LocalDate.now(java.time.ZoneId.of("Africa/Kigali"))
            val fixture =
                JSONObject()
                    .put("language", "en")
                    .put("issues", JSONArray(listOf(issue("fixture", day.toString(), day.plusDays(2).toString()))))
                    .put(
                        "payments",
                        JSONArray().put(JSONObject().put("date", day.plusDays(3).toString()).put("kind", "coupon")),
                    )
            NextWidgetStore.save(context, fixture.toString())
            instrumentation.runOnMainSync {
                for (medium in listOf(false, true)) {
                    val view = NextWidgetStore.render(context, medium).apply(context, FrameLayout(context))
                    // An unattached render has no launcher parent to resolve inherited RTL properties.
                    // Resolve the English fixture direction before measuring relative drawables.
                    view.layoutDirection = View.LAYOUT_DIRECTION_LTR
                    assertNotNull(view.findViewById<View>(R.id.next_title))
                    assertEquals("Closes", view.findViewById<TextView>(R.id.next_status).text.toString())
                    if (medium) {
                        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.next_secondary).visibility)
                        assertEquals("Coupon", view.findViewById<TextView>(R.id.next_second_title).text.toString())
                    }
                    val density = context.resources.displayMetrics.density
                    val width = ((if (medium) 320 else 160) * density).toInt()
                    val height = (160 * density).toInt()
                    view.measure(
                        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
                    )
                    view.layout(0, 0, width, height)
                    val heading = view.findViewById<TextView>(R.id.next_heading)
                    assertNotNull(heading.compoundDrawablesRelative[0])
                    assertTrue(
                        "Brand drawable must have measurable width",
                        heading.compoundDrawablesRelative[0].intrinsicWidth > 0,
                    )
                    assertTrue(
                        "Brand drawable must have drawable bounds",
                        heading.compoundDrawablesRelative[0].bounds.width() > 0,
                    )
                    assertTrue(
                        "Header text must leave room for its brand mark",
                        heading.compoundPaddingStart > heading.paddingStart,
                    )
                    assertTrue(
                        "Brand/header must remain visible",
                        heading.height >= heading.compoundDrawablesRelative[0].intrinsicHeight,
                    )
                    val title = view.findViewById<TextView>(R.id.next_title)
                    assertTrue("Event title needs remaining vertical space", title.height > 0)
                    if (medium) {
                        val primary = view.findViewById<View>(R.id.next_primary)
                        val secondary = view.findViewById<View>(R.id.next_secondary)
                        assertTrue(
                            "Both event columns must receive equal width",
                            kotlin.math.abs(primary.width - secondary.width) <= 1,
                        )
                        assertTrue("Columns must stay below the header", (primary.parent as View).top >= heading.bottom)
                        assertTrue(title.top >= view.findViewById<View>(R.id.next_date).bottom)
                    }
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    view.draw(Canvas(bitmap))
                    File(context.cacheDir, "next-widget-${if(medium) "medium" else "small"}.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    bitmap.recycle()
                }
            }
            val manager = AppWidgetManager.getInstance(context)
            for (provider in listOf(NextSmallWidget::class.java, NextMediumWidget::class.java)) {
                val info =
                    manager.getInstalledProvidersForPackage(context.packageName, null).first {
                        it.provider == ComponentName(context, provider)
                    }
                assertTrue(
                    info.widgetCategory and android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD != 0,
                )
                assertTrue(
                    info.widgetCategory and android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0,
                )
                assertTrue(info.initialKeyguardLayout != 0)
            }
            NextWidgetStore.save(context, null)
            assertEquals(0, NextWidgetStore.snapshot(context).length())
            instrumentation.runOnMainSync {
                for (medium in listOf(false, true)) {
                    val view = NextWidgetStore.render(context, medium).apply(context, FrameLayout(context))
                    // An unattached render has no launcher parent to resolve inherited RTL properties.
                    // Resolve the English fixture direction before measuring relative drawables.
                    view.layoutDirection = View.LAYOUT_DIRECTION_LTR
                    assertEquals("Open Inzira", view.findViewById<TextView>(R.id.next_title).text.toString())
                    assertEquals(View.GONE, view.findViewById<View>(R.id.next_date).visibility)
                    if (medium) {
                        assertEquals(View.GONE, view.findViewById<View>(R.id.next_secondary).visibility)
                        assertEquals(View.GONE, view.findViewById<View>(R.id.next_divider).visibility)
                        val density = context.resources.displayMetrics.density
                        val width = (320 * density).toInt()
                        val height = (160 * density).toInt()
                        view.measure(
                            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
                        )
                        view.layout(0, 0, width, height)
                        assertEquals(
                            "A single event must use the full row",
                            width - view.paddingLeft - view.paddingRight,
                            view.findViewById<View>(R.id.next_primary).width,
                        )
                    }
                }
            }
        } finally {
            val edit = context.getSharedPreferences("portfolio.next-widget", 0).edit().clear()
            (before["snapshot"] as? String)?.let { edit.putString("snapshot", it) }
            (before["updated"] as? Long)?.let { edit.putLong("updated", it) }
            edit.commit()
            NextWidgetStore.updateAll(context)
        }
    }
}
