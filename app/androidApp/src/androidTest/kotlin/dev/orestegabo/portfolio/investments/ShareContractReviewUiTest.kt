package dev.orestegabo.portfolio.investments

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.*
import org.junit.Test

/** Synthetic account and parser proposals only. No real files, network or account writes. */
class ShareContractReviewUiTest {
    @Test
    fun revisedContractNeedsAnExplicitChoiceAndKeepsOldAndNewValuesPrivate() {
        val ui = UsabilityTestDriver()
        UsabilityPreferences().use {
            for ((sameReference, dark) in listOf(true to false, false to true)) {
                ui.instrumentation.targetContext
                    .getSharedPreferences("connection", 0)
                    .edit()
                    .putString("theme", if (dark) "dark" else "light")
                    .commit()
                val saved =
                    fields(100, 10171.0)
                        .put("id", "saved-purchase")
                        .put("status", "active")
                        .put("contractDocumentId", "previous-contract")
                val incoming = fields(110, 11188.1).put("settlementDate", "2000-01-21")
                if (!sameReference) incoming.put("contractNote", "SYNTHETIC-REVISED")
                withImportReview(ui, incoming, purchases = listOf(saved), scale = if (dark) 1.6f else 1f) {
                    fixture,
                    scene ->
                    ui.scroll("Update an existing purchase")
                    ui.scroll("Save purchase and PDF")
                    assertFalse(saveEnabled(ui, "Save purchase and PDF"))
                    assertNoWrites(fixture)
                    if (sameReference) {
                        assertFalse(ui.nodes().any { ui.matches(it, "This is a separate purchase") })
                    } else {
                        ui.scroll("This is a separate purchase")
                        ui.click("This is a separate purchase")
                        ui.scroll("Save purchase and PDF")
                        assertTrue(saveEnabled(ui, "Save purchase and PDF"))
                        assertNoWrites(fixture)
                    }
                    ui.scroll("100 shares · 18 Jan 2000")
                    ui.click("100 shares · 18 Jan 2000")
                    ui.scroll("Review changes")
                    ui.scroll("RWF 100 → RWF 110")
                    ui.await("RWF 100 → RWF 110")
                    ui.scroll("20 Jan 2000 → 21 Jan 2000")
                    ui.await("20 Jan 2000 → 21 Jan 2000")
                    ui.scroll("Update existing purchase")
                    assertTrue(saveEnabled(ui, "Update existing purchase"))
                    assertNoWrites(fixture)
                    assertEquals(1, fixture.model.holdings.size)
                    assertEquals(100.0, fixture.model.holdings.single().optDouble("pricePerShare"), 0.0)

                    scene.onActivity { fixture.model.toggleNumberVisibility() }
                    ui.scroll("Financial numbers hidden")
                    ui.await("Financial numbers hidden")
                    assertTrue(fixture.model.numbersHidden)
                    assertFalse(
                        ui.nodes().any { node ->
                            node.isVisibleToUser &&
                                (node.text?.toString().orEmpty() + node.contentDescription?.toString().orEmpty()).let {
                                    "RWF" in it && Regex("\\d").containsMatchIn(it)
                                }
                        },
                    )
                    assertNoWrites(fixture)
                    scene.onActivity { fixture.model.toggleNumberVisibility() }
                    ui.scroll("RWF 100 → RWF 110")
                    ui.await("RWF 100 → RWF 110")
                    assertFalse(fixture.model.numbersHidden)
                    ui.scroll("Update existing purchase")
                    assertTrue(saveEnabled(ui, "Update existing purchase"))
                    assertNoWrites(fixture)
                }
            }
        }
    }

    @Test
    fun failedGenericConfirmationKeepsChoicesAndCanSaveASeparatePurchaseInstead() {
        val ui = UsabilityTestDriver()
        val incoming = fields(110, 11188.1)
        val pending =
            fields(100, 10171.0)
                .put("id", "pending-one")
                .put("status", "pending")
                .put("requestDate", "1999-12-31")
                .put("version", 2)
                .put("estimatedTotal", 10171.0)
        UsabilityPreferences().use {
            withImportReview(ui, incoming, pending = listOf(pending)) { fixture, _ ->
                fixture.shareConfirmationFailure = true
                ui.scroll("TEST · 100 shares")
                ui.click("TEST · 100 shares")
                ui.scroll("Save PDF and confirm purchase")
                ui.click("Save PDF and confirm purchase")
                ui.waitUntil("failed confirmation retains the pending record") {
                    !fixture.model.busy && fixture.model.error != null && fixture.shareConfirmationCalls.get() == 1
                }
                assertEquals(1, fixture.model.shareOrders.size)
                assertTrue(fixture.model.holdings.isEmpty())
                assertTrue(fixture.confirmedOrders.isEmpty())
                assertEquals(0, fixture.createdSharePurchases.get())
                assertEquals(1, fixture.uploadedContracts.get())
                ui.scroll("Is this your pending purchase?")
                ui.await("Is this your pending purchase?")
                ui.scroll("This is a separate purchase")
                ui.click("This is a separate purchase")
                ui.scroll("Retry save")
                assertTrue(saveEnabled(ui, "Retry save"))
                // Choosing a different action must clear the failed attempt's order ID, not retry its confirmation.
                ui.click("Retry save")
                ui.waitUntil("separate purchase saved without confirming the pending order") {
                    !fixture.model.busy && fixture.model.error == null && fixture.model.holdings.size == 1
                }
                assertEquals(1, fixture.shareConfirmationCalls.get())
                assertTrue(fixture.confirmedOrders.isEmpty())
                assertEquals(1, fixture.model.shareOrders.size)
                assertEquals(1, fixture.createdSharePurchases.get())
                assertEquals(1, fixture.uploadedContracts.get())
                assertEquals(11188.1, fixture.model.holdings.single().optDouble("netAmountPayable"), 0.0)
            }
        }
    }

    @Test
    fun changedPriceAcrossYearBoundaryRequiresChoiceAndConfirmsOnlyTheChosenOrder() {
        val ui = UsabilityTestDriver()
        val incoming = fields(110, 11188.1)
        val pending =
            fields(100, 10171.0)
                .put("id", "pending-one")
                .put("status", "pending")
                .put("requestDate", "1999-12-31")
                .put("version", 2)
                .put("estimatedTotal", 10171.0)
        UsabilityPreferences().use {
            withImportReview(ui, incoming, pending = listOf(pending)) { fixture, _ ->
                ui.scroll("Is this your pending purchase?")
                ui.scroll("Save purchase and PDF")
                assertFalse(saveEnabled(ui, "Save purchase and PDF"))
                assertNoWrites(fixture)
                ui.scroll("This is a separate purchase")
                ui.click("This is a separate purchase")
                ui.scroll("Save purchase and PDF")
                assertTrue(saveEnabled(ui, "Save purchase and PDF"))
                assertNoWrites(fixture)
                ui.scroll("TEST · 100 shares")
                ui.click("TEST · 100 shares")
                ui.scroll("Save PDF and confirm purchase")
                assertTrue(saveEnabled(ui, "Save PDF and confirm purchase"))
                assertNoWrites(fixture)
                ui.click("Save PDF and confirm purchase")
                ui.waitUntil("one explicitly confirmed order with actual execution values") {
                    !fixture.model.busy && fixture.model.shareOrders.isEmpty() && fixture.model.holdings.size == 1
                }
                assertEquals(listOf("pending-one"), fixture.confirmedOrders.toList())
                assertEquals(0, fixture.createdSharePurchases.get())
                assertEquals(1, fixture.uploadedContracts.get())
                val purchase = fixture.model.holdings.single()
                assertEquals(110.0, purchase.optDouble("pricePerShare"), 0.0)
                assertEquals(11188.1, purchase.optDouble("netAmountPayable"), 0.0)
                assertEquals("2000-01-18", purchase.text("tradeDate"))
            }
        }
    }

    private fun fields(price: Int, cashCost: Double) =
        JsonRecord()
            .put("ticker", "TEST")
            .put("isin", "RWTEST000001")
            .put("securityName", "Synthetic UI company")
            .put("currency", "RWF")
            .put("exchange", "RSE")
            .put("shares", 100)
            .put("pricePerShare", price)
            .put("grossConsideration", price * 100)
            .put("totalCharges", if (price == 100) 171 else 188.1)
            .put("netAmountPayable", cashCost)
            .put("tradeDate", "2000-01-18")
            .put("settlementDate", "2000-01-20")
            .put("broker", "Synthetic broker")
            .put("contractNote", "SYNTHETIC-001")

    private fun withImportReview(
        ui: UsabilityTestDriver,
        fields: JsonRecord,
        purchases: List<JsonRecord> = emptyList(),
        pending: List<JsonRecord> = emptyList(),
        scale: Float = 1f,
        check: (UiQualityPortfolioFixture, ActivityScenario<GuestExperienceHostActivity>) -> Unit,
    ) {
        val review =
            JsonRecord()
                .put("kind", "equity")
                .put("fields", fields)
                .put("missingFields", JsonList())
                .put("warnings", JsonList())
        val actions =
            object : NativeActions {
                override val pickedPdfName = "synthetic-revised-contract.pdf"

                override suspend fun pickPdf(onSelected: () -> Unit): ByteArray {
                    onSelected()
                    return readerFixturePdf()
                }

                override suspend fun savePdf(fileName: String, bytes: ByteArray) = false

                override fun openUrl(url: String) = error("No external navigation")

                override fun shareText(text: String) = error("No external sharing")
            }
        val engine =
            object : InvestmentEngine {
                override var onProgress: (String) -> Unit = {}

                override suspend fun run(command: String, payload: JsonRecord, pdf: ByteArray?) = review

                override fun cancel() = Unit

                override fun destroy() = Unit
            }
        UiQualityPortfolioFixture(purchaseRecords = purchases, pendingRecords = pending).use { fixture ->
            ActivityScenario.launch(GuestExperienceHostActivity::class.java).use { scene ->
                scene.onActivity { host ->
                    host.viewModelStore.put("share-contract-review", fixture.model)
                    fixture.start()
                }
                fixture.ready(ui) { block -> scene.onActivity { block() } }
                scene.onActivity { host ->
                    host.setContent {
                        val density = LocalDensity.current
                        CompositionLocalProvider(
                            LocalDensity provides Density(density.density, scale),
                            LocalNativeActions provides actions,
                            LocalImportEngine provides engine,
                        ) {
                            InvestmentApp(fixture.model)
                        }
                    }
                }
                ui.scroll("Add purchase")
                ui.click("Add purchase")
                check(fixture, scene)
            }
        }
    }

    private fun saveEnabled(ui: UsabilityTestDriver, label: String): Boolean {
        var node = ui.await(label)
        while (!node.isClickable && node.parent != null) node = node.parent
        return node.isEnabled
    }

    private fun assertNoWrites(fixture: UiQualityPortfolioFixture) {
        assertTrue(fixture.confirmedOrders.isEmpty())
        assertEquals(0, fixture.createdSharePurchases.get())
        assertEquals(0, fixture.uploadedContracts.get())
    }
}
