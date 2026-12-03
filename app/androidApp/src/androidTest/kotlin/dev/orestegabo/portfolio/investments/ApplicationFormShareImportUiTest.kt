package dev.orestegabo.portfolio.investments

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.core.app.ActivityScenario
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.*
import org.junit.Test

class ApplicationFormShareImportUiTest {
    @Test
    fun sharedBlankFormNeedsExplicitConsentAndNeverCreatesAPurchase() {
        val ui = UsabilityTestDriver()
        fun printed(date: LocalDate) =
            "${date.day.toString().padStart(2,'0')}/${(date.month.ordinal+1).toString().padStart(2,'0')}/${date.year}"
        val auction = Today + DatePeriod(days = 2)
        val settlement = auction + DatePeriod(days = 2)
        val maturity = settlement + DatePeriod(years = 7)
        val issue =
            JsonRecord()
                .put("id", "synthetic-application")
                .put("kind", "reopen")
                .put("title", "Synthetic reopened bond")
                .put("tenorYears", 7)
                .put("announcementDate", Today.toString())
                .put("openBookDate", Today.toString())
                .put("closingBookDate", auction.toString())
                .put("settlementDate", settlement.toString())
                .put("maturityDate", maturity.toString())
        val text =
            """TREASURY BOND APPLICATION FORM
T-Bond n°: FXD 1/${auction.year}/7yrs DATED ${printed(auction)}
Tenor: 7 years
Reopen date: ${printed(auction)}
Settlement Date (T+2): ${printed(settlement)}
Redemption date: ${printed(maturity)}
"""
        val sourcePdf = applicationFormFixturePdf(text)
        val engine =
            LocalInvestmentEngine(androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext)
        val actions =
            object : NativeActions {
                override suspend fun pickPdf(onSelected: () -> Unit): ByteArray? =
                    error("Shared PDF should not reopen picker")

                override suspend fun savePdf(fileName: String, bytes: ByteArray) = false

                override fun openUrl(url: String) {}

                override fun shareText(text: String) {}
            }
        UsabilityPreferences().use {
            UiQualityPortfolioFixture(lotCount = 0, owner = true, calendarRecords = listOf(issue)).use { fixture ->
                ActivityScenario.launch(GuestExperienceHostActivity::class.java).use { scene ->
                    scene.onActivity { host ->
                        host.viewModelStore.put("application-import", fixture.model)
                        fixture.start()
                    }
                    fixture.ready(ui) { block -> scene.onActivity { block() } }
                    scene.onActivity { host ->
                        assertTrue(NativePdfInbox.offer(sourcePdf, "synthetic-application-form", "application.pdf"))
                        host.setContent {
                            CompositionLocalProvider(
                                LocalNativeActions provides actions,
                                LocalImportEngine provides engine,
                            ) {
                                InvestmentApp(fixture.model)
                            }
                        }
                    }
                    ui.await("Application form detected")
                    ui.scroll("Publish shared form")
                    assertEquals(0, fixture.uploadedContracts.get())
                    val button = ui.await("Publish shared form")
                    var parent = button
                    while (!parent.isClickable && parent.parent != null) parent = parent.parent
                    assertFalse("Sharing requires explicit consent", parent.isEnabled)
                    ui.scroll("Confirm this is a blank form with no personal details.")
                    ui.click("Confirm this is a blank form with no personal details.")
                    ui.scroll("Publish shared form")
                    ui.click("Publish shared form")
                    ui.waitUntil("shared application saved") {
                        !fixture.model.busy && fixture.uploadedContracts.get() == 1 && fixture.model.error == null
                    }
                    assertEquals(1, fixture.uploadedContracts.get())
                    assertEquals(0, fixture.createdBondPurchases.get())
                    assertTrue(fixture.model.purchases.isEmpty())
                    assertTrue(fixture.model.holdings.isEmpty())
                }
            }
        }
        NativePdfInbox.dismiss()
        engine.destroy()
    }
}
