package dev.orestegabo.portfolio.investments

import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.core.app.ActivityScenario
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Test

class InvestmentYearRecapUiTest {
    @Test
    fun notificationOpensTheSavedRecapFromThePortfolio() {
        val ui = UsabilityTestDriver()
        val year = Today.year - 1
        val purchase =
            sharePurchase("$year-03-15", "BK Group", "BOK", 6_000)
                .put("id", "recap-share")
                .put("netAmountPayable", 600_000)
        UsabilityPreferences().use {
            UiQualityPortfolioFixture(purchaseRecords = listOf(purchase), recapStorage = RecapTestStorage()).use {
                fixture ->
                ActivityScenario.launch(GuestExperienceHostActivity::class.java).use { scene ->
                    scene.onActivity { host ->
                        host.viewModelStore.put("recap-notice", fixture.model)
                        fixture.start()
                        host.setContent {
                            CompositionLocalProvider(
                                LocalNativeActions provides rememberNativeActions(),
                                LocalImportEngine provides RecapUnusedEngine,
                            ) {
                                InvestmentApp(fixture.model)
                            }
                        }
                    }
                    ui.waitUntil("unread recap notification") { fixture.model.unreadNotifications == 1 }
                    ui.click("Notifications")
                    ui.await("Your $year recap is ready")
                    ui.click("Watch recap")
                    ui.await("Play recap")
                    ui.await(year.toString())
                    ui.waitUntil("recap notification read") { fixture.model.unreadNotifications == 0 }
                    ui.click("Close recap")
                    ui.await("Your $year recap is ready")
                }
            }
        }
    }

    @Test
    fun chatPlaysThePreviewAndItsLocalNotificationReopensThePlayerPaused() {
        val ui = UsabilityTestDriver()
        val year = Today.year
        val purchase =
            sharePurchase("$year-01-01", "BK Group", "BOK", 6_000)
                .put("id", "recap-preview-share")
                .put("netAmountPayable", 600_000)
        UsabilityPreferences().use {
            UiQualityPortfolioFixture(purchaseRecords = listOf(purchase), recapStorage = RecapTestStorage()).use {
                fixture ->
                ActivityScenario.launch(GuestExperienceHostActivity::class.java).use { scene ->
                    scene.onActivity { host ->
                        host.viewModelStore.put("chat-recap-preview", fixture.model)
                        fixture.start()
                        host.setContent {
                            CompositionLocalProvider(
                                LocalNativeActions provides rememberNativeActions(),
                                LocalImportEngine provides RecapUnusedEngine,
                            ) {
                                InvestmentApp(fixture.model)
                            }
                        }
                    }
                    try {
                        ui.await("Notifications")
                        scene.onActivity { NativeAppActions.requestRecapPreviewNotice() }
                        ui.await("Attach PDF")
                        ui.waitUntil("unread preview notification") { fixture.model.unreadNotifications == 1 }
                        ui.click("Watch recap")
                        ui.await("Pause recap")
                        ui.waitUntil("the chat recap advances") { (recapSlider(ui)?.rangeInfo?.current ?: 0f) > 0f }
                        scene.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                        ui.await("Watch recap")
                        ui.await("Attach PDF")

                        ui.click("Back")
                        ui.click("Home")
                        ui.click("Notifications")
                        ui.await("Your $year recap preview is ready")
                        ui.click("Watch recap")
                        ui.await("Play recap")
                        ui.await(year.toString())
                        ui.waitUntil("preview notification read") { fixture.model.unreadNotifications == 0 }
                        ui.click("Close recap")
                        ui.await("Watch recap")
                        ui.await("Attach PDF")
                    } finally {
                        scene.onActivity { NativeAppActions.clear() }
                    }
                }
            }
        }
    }

    @Test
    fun investingOpensYearEndStoryAndReplaysItWithNumbersHidden() {
        val ui = UsabilityTestDriver()
        val year = Today.year - 1
        val createdAt = "$year-01-01T10:00:00Z"
        val monthlyGoal = InvestmentGoal(monthlyAmount = 700_000)
        val yearlyGoal = InvestmentGoal(yearlyAmount = 1_000_000, period = InvestmentGoalPeriod.YEARLY)
        val repository = LocalGuestPortfolioRepository(RecapTestStorage(), now = { createdAt })
        val archive = RecapTestStorage()
        runBlocking {
            repository.setInvestmentGoal(yearlyGoal)
            repository.saveShare(sharePurchase("$year-01-15", "BK Group", "BOK", 6_000))
            repository.saveShare(sharePurchase("$year-09-10", "I&M Bank", "IMR", 4_500))
            repository.saveBond(treasuryPurchase(year))
            archive.write(
                JsonRecord()
                    .put("version", 1)
                    .put("guestCreatedAt", createdAt)
                    .put(
                        "checkpoints",
                        JsonList(
                            listOf(
                                JsonRecord().put("month", "$year-01-01").put("goal", monthlyGoal.toRecord()),
                                JsonRecord().put("month", "$year-02-01").put("goal", yearlyGoal.toRecord()),
                            ),
                        ),
                    )
                    .put("recaps", JsonList())
                    .toString()
                    .encodeToByteArray(),
            )
        }
        val settings =
            object : ServerSettings {
                override fun readSessionChoice() = "guest-personal-v1"

                override fun readLanguage() = "en"

                override fun readOrigin(): String? = null

                override fun writeOrigin(origin: String) = Unit

                override fun readScreenCaptureAllowed() = true

                override fun investmentRecapStorage(workspace: String): GuestSnapshotStorage? = archive.takeIf {
                    workspace == "guest"
                }
            }
        UsabilityPreferences().use {
            ActivityScenario.launch(GuestExperienceHostActivity::class.java).use { scene ->
                lateinit var model: PortfolioModel
                scene.onActivity { host ->
                    AppLanguage.initialize(settings)
                    model =
                        PortfolioModel(
                            settings,
                            guestRepository = repository,
                            apiFactory = { error("The local recap must not use a private backend") },
                        )
                    host.viewModelStore.put("investment-year-recap", model)
                    host.setContent {
                        CompositionLocalProvider(
                            LocalNativeActions provides rememberNativeActions(),
                            LocalImportEngine provides RecapUnusedEngine,
                        ) {
                            InvestmentApp(model)
                        }
                    }
                }
                ui.waitUntil("guest investment history") { model.historyComplete }
                ui.click("Settings")
                ui.scroll("Investing")
                ui.click("Investing")
                ui.await("Your year in Inzira")
                ui.click("Mute recap")
                ui.await("Unmute recap")
                ui.click("Play recap")
                ui.waitUntil("the recap playback advances") { (recapSlider(ui)?.rangeInfo?.current ?: 0f) > 0f }
                ui.click("Pause recap")

                seekRecap(ui, .24f)
                ui.await("Your investment timeline")
                seekRecap(ui, .27f)
                ui.waitUntil("the completed year's contribution total") { hasVisibleText(ui, "RWF 1,200,000") }
                seekRecap(ui, .35f)
                ui.scroll("Treasury bond purchases")
                seekRecap(ui, .43f)
                ui.scroll("BK Group (BOK)")
                seekRecap(ui, .47f)
                ui.scroll("I&M Bank (IMR)")
                seekRecap(ui, .56f)
                ui.scroll("Rwanda Stock Exchange")
                ui.scroll("BK Group (BOK)")
                ui.scroll("I&M Bank (IMR)")
                ui.scroll("4,500 shares purchased")
                seekRecap(ui, .68f)
                ui.scroll("Yearly goal reached")
                seekRecap(ui, .82f)
                ui.scroll("Monthly goal progress")
                ui.scroll("RWF 100,000 remaining")
                seekRecap(ui, 1f)
                ui.await("Looking ahead")
                ui.click("Replay recap")
                ui.await("Your year in Inzira")

                scene.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                val replay = "Replay $year recap"
                ui.scroll(replay)
                ui.waitUntil("the recap is marked as presented") {
                    runBlocking {
                        archive.read()?.decodeToString()?.let(::JsonRecord)?.optInt("lastPresentedYear") == year
                    }
                }
                scene.onActivity { model.updateInvestmentGoal(yearlyGoal.copy(yearlyAmount = 2_000_000L)) }
                ui.waitUntil("the current yearly goal changes") { model.investmentGoal.yearlyAmount == 2_000_000L }
                ui.click(replay)
                ui.await("Play recap")
                seekRecap(ui, .68f)
                ui.scroll("Yearly goal reached")
                ui.click("Close recap")

                ui.scroll(replay)
                scene.onActivity { model.toggleNumberVisibility() }
                ui.click(replay)
                ui.await("Play recap")
                seekRecap(ui, .24f)
                ui.await("Financial numbers hidden")
                assertFalse(hasVisibleText(ui, "RWF 1,200,000"))
                seekRecap(ui, .56f)
                ui.await("Financial numbers hidden")
                assertFalse(hasVisibleText(ui, "Rwanda Stock Exchange"))
                assertFalse(hasVisibleText(ui, "BK Group (BOK)"))
                seekRecap(ui, .68f)
                assertFalse(hasVisibleText(ui, "Yearly goal reached"))
                assertFalse(hasVisibleText(ui, "RWF 100,000 remaining"))
                ui.click("Close recap")
                ui.scroll(replay)
            }
        }
    }

    private fun recapSlider(ui: UsabilityTestDriver): AccessibilityNodeInfo? {
        val labelled = ui.nodes().firstOrNull { ui.matches(it, "Recap playback position") }
        return generateSequence(labelled) { it.parent }
            .firstOrNull {
                AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS in it.actionList
            }
    }

    private fun seekRecap(ui: UsabilityTestDriver, position: Float) {
        val arguments =
            Bundle().apply {
                putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, position)
            }
        ui.waitUntil("seekable recap timeline") {
            recapSlider(ui)
                ?.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id, arguments) == true
        }
        ui.waitUntil("recap timeline moves to $position") {
            recapSlider(ui)?.rangeInfo?.current?.let { abs(it - position) < .02f } == true
        }
    }

    private fun hasVisibleText(ui: UsabilityTestDriver, text: String): Boolean =
        ui.nodes().any { node ->
            node.isVisibleToUser && listOf(node.text, node.contentDescription).any { it?.contains(text) == true }
        }

    private fun sharePurchase(date: String, company: String, ticker: String, shares: Int) =
        JsonRecord()
            .put("securityName", company)
            .put("ticker", ticker)
            .put("exchange", "RSE")
            .put("currency", "RWF")
            .put("status", "active")
            .put("tradeDate", date)
            .put("settlementDate", date)
            .put("shares", shares)
            .put("pricePerShare", 100)
            .put("brokerageCommission", 0)
            .put("rseTransactionFee", 0)
            .put("csdTransactionLevy", 0)
            .put("cmaTransactionFee", 0)

    private fun treasuryPurchase(year: Int) =
        JsonRecord()
            .put("bondName", "Treasury bond")
            .put("issuer", "Government of Rwanda")
            .put("instrumentType", "treasury")
            .put("currency", "RWF")
            .put("status", "active")
            .put("purchaseDate", "$year-09-15")
            .put("settlementDate", "$year-09-16")
            .put("maturityDate", "${year + 5}-09-15")
            .put("faceValue", 150_000)
            .put("pricePercent", 100)
            .put("feesPaid", 0)
            .put("accruedInterestPaid", 0)
            .put("couponRate", .115)
            .put("withholdingTaxRate", .05)
            .put("couponFrequency", 2)
            .put("scheduleConfidence", "estimated")

    private class RecapTestStorage : GuestSnapshotStorage {
        @Volatile private var bytes: ByteArray? = null

        override suspend fun read() = bytes?.copyOf()

        override suspend fun write(bytes: ByteArray) {
            this.bytes = bytes.copyOf()
        }
    }

    private object RecapUnusedEngine : InvestmentEngine {
        override var onProgress: (String) -> Unit = {}

        override suspend fun run(command: String, payload: JsonRecord, pdf: ByteArray?): JsonRecord =
            error("The recap must not import a document")

        override fun cancel() = Unit

        override fun destroy() = Unit
    }
}
