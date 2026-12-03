@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.orestegabo.portfolio.investments

import androidx.lifecycle.ViewModelStore
import dev.orestegabo.portfolio.network.PortfolioApi
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import kotlin.test.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*

class ImportConversationModelTest {
    @Test
    fun legacyPurchaseWithoutPdfStillUploadsAndSubmitsItsEvidence() = runTest {
        val f =
            Fixture().apply {
                savedPurchase = JsonRecord(fields.toString()).put("id", "purchase-id").put("status", "active")
            }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            assertEquals(ImportState.REVIEW, m.activeImportReceipt()?.state)
            m.saveImportedPurchase(f.review, f.fields, null) {}
            advanceUntilIdle()
            assertEquals(1, f.uploads)
            assertEquals(1, f.writes)
            assertEquals("doc-id", f.savedPurchase?.text("confirmationDocumentId"))
            assertEquals(ImportState.SAVED, m.activeImportReceipt()?.state)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun statementSelectionDetachesTheOriginalPurchaseTargetWithoutSavingAHolding() = runTest {
        val f = Fixture()
        f.review.put("kind", "statement").put("toDate", "2026-09-30").put("rows", JsonList())
        val m = model(f)
        try {
            advanceUntilIdle()
            var reviewed = false
            m.importPurchasePdf(
                f.actions(),
                f.engine,
                bondOnly = true,
                expectedStatement = JsonRecord().put("id", "missing-id").put("kind", "bond"),
                targetPurchaseId = "pending-id",
            ) {
                reviewed = true
            }
            advanceUntilIdle()
            assertTrue(reviewed)
            val receipt = assertNotNull(m.activeImportReceipt())
            assertEquals("statement", receipt.kind)
            assertEquals("", receipt.targetId)
            assertEquals("", receipt.statementId)
            assertEquals(0, f.uploads)
            assertEquals(0, f.writes)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    private fun shareFixture() =
        Fixture().apply {
            pendingOrder =
                JsonRecord()
                    .put("id", "order-id")
                    .put("version", 3)
                    .put("status", "pending")
                    .put("currency", "RWF")
                    .put("ticker", "BOK")
                    .put("shares", 1000)
                    .put("estimatedTotal", 732312)
                    .put("requestDate", Today.toString())
            review
                .put("kind", "equity")
                .put(
                    "fields",
                    JsonRecord()
                        .put("securityName", "Bank of Kigali")
                        .put("ticker", "BOK")
                        .put("currency", "RWF")
                        .put("shares", 1000)
                        .put("pricePerShare", 721)
                        .put("grossConsideration", 721000)
                        .put("totalCharges", 12329.1)
                        .put("netAmountPayable", 733329.1)
                        .put("tradeDate", Today.toString())
                        .put("contractNote", "CONTRACT-TEST")
                        .put("broker", "BK Capital"),
                )
        }

    @Test
    fun shareContractCompletesTheExistingPendingOrderWithActualCostsAndOnePdfEvenAfterLostResponse() = runTest {
        val f = shareFixture()
        val m = model(f)
        try {
            advanceUntilIdle()
            assertEquals(732312.0, m.portfolio.summary(Today).single().shareCashCost)
            m.importPurchasePdf(f.actions(), f.engine, targetPurchaseId = "share-order:order-id") {}
            advanceUntilIdle()
            assertEquals(ImportState.REVIEW, m.activeImportReceipt()?.state)
            assertEquals("order-id", f.review.text("pendingOrderId"))
            f.failConfirmResponse = true
            m.saveImportedPurchase(f.review, pendingShareContractInput(f.review, f.pendingOrder!!), null) {}
            advanceUntilIdle()
            assertNotNull(m.error)
            f.failConfirmResponse = false
            m.saveImportedPurchase(f.review, importedPurchaseInput(f.review), null) {}
            advanceUntilIdle()
            assertNull(m.error)
            assertEquals(1, f.uploads)
            assertEquals(2, f.confirmations)
            assertEquals(0, f.equityPosts)
            assertTrue(m.shareOrders.isEmpty())
            assertEquals(1, m.holdings.size)
            assertEquals(733329.1, m.portfolio.summary(Today).single().shareCashCost)
            assertEquals(ImportState.SAVED, m.activeImportReceipt()?.state)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun generalShareImportOffersAMatchWithoutConfirmingUntilTheUserChooses() = runTest {
        val f = shareFixture().apply { pendingOrder!!.put("pricePerShare", 721) }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            assertEquals("", f.review.text("pendingOrderId"))
            assertEquals(listOf("order-id"), matchingPendingShareOrders(f.review, m.shareOrders).map { it.text("id") })
            assertEquals(0, f.confirmations)
            assertEquals(0, f.equityPosts)
            m.confirmImportedShareOrder(f.review, "order-id") {}
            advanceUntilIdle()
            assertNull(m.error)
            assertEquals(1, f.confirmations)
            assertEquals(0, f.equityPosts)
            assertEquals(1, f.uploads)
            assertTrue(m.shareOrders.isEmpty())
            assertEquals(1, m.holdings.size)
            assertEquals(733329.1, m.portfolio.summary(Today).single().shareCashCost)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun generalShareImportCanStillBeSavedAsASeparatePurchase() = runTest {
        val f = shareFixture().apply { pendingOrder!!.put("pricePerShare", 721) }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            m.saveImportedPurchase(f.review, importedPurchaseInput(f.review), null) {}
            advanceUntilIdle()
            assertNull(m.error)
            assertEquals(0, f.confirmations)
            assertEquals(1, f.equityPosts)
            assertEquals(1, m.shareOrders.size)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun changedOrMissingPendingMatchCannotBeConfirmedFromGeneralImport() = runTest {
        val f = shareFixture().apply { pendingOrder!!.put("pricePerShare", 721) }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            m.confirmImportedShareOrder(f.review, "missing-order") {}
            advanceUntilIdle()
            assertNotNull(m.error)
            assertEquals(0, f.uploads)
            assertEquals(0, f.confirmations)
            assertEquals(0, f.equityPosts)
            assertEquals("", f.review.text("pendingOrderId"))
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun alreadyImportedSharePurchaseCanClosePendingOrderWithoutUploadingOrCreatingAnotherHolding() = runTest {
        val f =
            shareFixture().apply {
                savedShare =
                    importedPurchaseInput(review)
                        .put("id", "share-id")
                        .put("contractDocumentId", "doc-id")
                        .put("settlementDate", review.getJSONObject("fields").text("tradeDate"))
            }
        val m = model(f)
        try {
            advanceUntilIdle()
            assertEquals(1, m.holdings.size)
            assertEquals(1, m.shareOrders.size)
            val before = m.holdings.single().toString()
            m.linkExistingSharePurchase(f.pendingOrder!!, m.holdings.single()) {}
            advanceUntilIdle()
            assertNull(m.error)
            assertEquals(0, f.uploads)
            assertEquals(0, f.equityPosts)
            assertEquals(1, f.confirmations)
            assertTrue(m.shareOrders.isEmpty())
            assertEquals(1, m.holdings.size)
            assertEquals(before, m.holdings.single().toString())
            assertEquals(733329.1, m.portfolio.summary(Today).single().shareCashCost)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fullHistoryKeepsPendingOrdersAndTheirProjectedCosts() = runTest {
        val f = shareFixture()
        val m = model(f)
        try {
            advanceUntilIdle()
            assertEquals(1, m.portfolio.shareOrders.size)
            m.loadInvestmentHistory(force = true)
            advanceUntilIdle()
            assertEquals(1, m.portfolio.shareOrders.size)
            assertEquals(732312.0, m.portfolio.summary(Today).single().shareCashCost)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun shareContractUsesItsActualTradeDateRatherThanThePendingRequestDate() = runTest {
        val f =
            shareFixture().apply {
                pendingOrder!!.put("requestDate", "2000-01-05")
                review.put("fields", review.getJSONObject("fields").put("tradeDate", "2000-01-08"))
            }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine, targetPurchaseId = "share-order:order-id") {}
            advanceUntilIdle()
            assertNull(m.error)
            val actual = pendingShareContractInput(f.review, f.pendingOrder!!)
            assertEquals("2000-01-08", actual.text("tradeDate"))
            m.saveImportedPurchase(f.review, actual, null) {}
            advanceUntilIdle()
            assertNull(m.error)
            assertEquals("2000-01-08", f.savedShare?.text("tradeDate"))
            assertTrue(m.shareOrders.isEmpty())
            assertEquals(1, m.holdings.size)
            assertEquals(733329.1, m.portfolio.summary(Today).single().shareCashCost)
            val entries =
                shareHistoryEntries(
                    m.holdings,
                    m.portfolio.shareOrders,
                    JsonRecord().put("ticker", "BOK").put("currency", "RWF"),
                )
            assertIs<ShareHistoryEntry.Purchase>(entries.single())
            assertEquals("2000-01-08", entries.single().date.toString())
            assertEquals(1, f.confirmations)
            assertEquals(0, f.equityPosts)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun mismatchedShareContractCannotUploadOrCompleteAnOrder() = runTest {
        val f = shareFixture().apply { review.put("fields", review.getJSONObject("fields").put("shares", 500)) }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine, targetPurchaseId = "share-order:order-id") {}
            advanceUntilIdle()
            assertNotNull(m.error)
            assertEquals(0, f.uploads)
            assertEquals(0, f.confirmations)
            assertEquals(0, f.equityPosts)
            assertEquals(1, m.shareOrders.size)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    private class Settings : ServerSettings {
        val history = mutableMapOf<String, String>()

        override fun readOrigin() = "https://imports.example.test"

        override fun writeOrigin(origin: String) {}

        override fun readImportHistory(account: String) = history[account]

        override fun writeImportHistory(account: String, history: String) {
            this.history[account] = history
        }
    }

    private class Fixture {
        val settings = Settings()
        val store = ViewModelStore()
        var account = "alice"
        var uploads = 0
        var writes = 0
        var lostResponse = false
        var failParse = false
        var failStatement = false
        var statementWrites = 0
        var savedPurchase: JsonRecord? = null
        var pendingOrder: JsonRecord? = null
        var savedShare: JsonRecord? = null
        var confirmations = 0
        var equityPosts = 0
        var failConfirmResponse = false
        val bytes = "%PDF-1.7 synthetic import\n%%EOF".encodeToByteArray()
        val fields =
            JsonRecord()
                .put("issuer", "Government of Rwanda")
                .put("bondName", "Test bond")
                .put("isin", "RWTEST000001/MN")
                .put("currency", "RWF")
                .put("purchaseDate", "2026-10-23")
                .put("settlementDate", "2026-10-23")
                .put("maturityDate", "2046-09-28")
                .put("firstCouponDate", "2027-04-23")
                .put("tenorYears", 20)
                .put("faceValue", 1000000)
                .put("pricePercent", 100)
                .put("couponRate", .12)
                .put("feesPaid", 11000)
        val review =
            JsonRecord()
                .put("kind", "bond")
                .put("fields", fields)
                .put("missingFields", JsonList())
                .put("warnings", JsonList())
        val engine =
            object : InvestmentEngine {
                override var onProgress: (String) -> Unit = {}

                override suspend fun run(command: String, payload: JsonRecord, pdf: ByteArray?): JsonRecord {
                    if (failParse) throw IllegalArgumentException("Could not read this PDF.")
                    return review
                }

                override fun cancel() {}

                override fun destroy() {}
            }
        var picks = 0

        fun actions(data: ByteArray = bytes) =
            object : NativeActions {
                override val pickedPdfName = "receipt.pdf"

                override suspend fun pickPdf(onSelected: () -> Unit): ByteArray {
                    picks++
                    onSelected()
                    return data
                }

                override suspend fun savePdf(fileName: String, bytes: ByteArray) = false

                override fun openUrl(url: String) {}

                override fun shareText(text: String) {}
            }
    }

    private fun TestScope.model(f: Fixture): PortfolioModel {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        return PortfolioModel(
                f.settings,
                importWorkDispatcher = dispatcher,
                assets = { "[]".encodeToByteArray() },
                apiFactory = { origin ->
                    PortfolioApi(
                        origin,
                        MockEngine(
                            MockEngineConfig().apply {
                                this.dispatcher = dispatcher
                                addHandler { request ->
                                    fun body() =
                                        JsonRecord(
                                            (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString(),
                                        )
                                    when (request.url.encodedPath) {
                                        "/api/bonds/auth/session" ->
                                            respond(
                                                """{"authenticated":true,"user":{"id":"${f.account}","email":"demo@example.test"}}""",
                                            )
                                        "/api/bonds/mobile-overview" -> respond("{}", HttpStatusCode.NotFound)
                                        "/api/bonds/purchases" ->
                                            if (request.method == HttpMethod.Post) {
                                                f.writes++
                                                f.savedPurchase = body().put("id", "purchase-id")
                                                respond(
                                                    """{"purchase":{"id":"purchase-id"}}""",
                                                    if (f.lostResponse) HttpStatusCode.ServiceUnavailable
                                                    else HttpStatusCode.OK,
                                                )
                                            } else
                                                respond(
                                                    JsonRecord()
                                                        .put("purchases", JsonList(listOfNotNull(f.savedPurchase)))
                                                        .toString(),
                                                )
                                        "/api/bonds/share-orders" ->
                                            respond(
                                                JsonRecord()
                                                    .put("orders", JsonList(listOfNotNull(f.pendingOrder)))
                                                    .toString(),
                                            )
                                        "/api/bonds/share-orders/order-id/confirm" -> {
                                            val payload = body()
                                            assertEquals(3, payload.optInt("version"))
                                            assertTrue(payload.optBoolean("confirmed"))
                                            f.confirmations++
                                            val purchase = payload.getJSONObject("purchase")
                                            assertEquals("doc-id", purchase.text("contractDocumentId"))
                                            assertEquals(721.0, purchase.optDouble("pricePerShare"))
                                            if (f.savedShare == null)
                                                f.savedShare = JsonRecord(purchase.toString()).put("id", "share-id")
                                            f.pendingOrder = null
                                            respond(
                                                f.savedShare!!.toString(),
                                                if (f.failConfirmResponse) HttpStatusCode.ServiceUnavailable
                                                else HttpStatusCode.OK,
                                            )
                                        }
                                        "/api/bonds/equities" -> {
                                            if (request.method == HttpMethod.Post) f.equityPosts++
                                            respond(
                                                JsonRecord()
                                                    .put("holdings", JsonList(listOfNotNull(f.savedShare)))
                                                    .toString(),
                                            )
                                        }
                                        "/api/bonds/documents" ->
                                            if (request.method == HttpMethod.Post) {
                                                f.uploads++
                                                respond("""{"documentId":"doc-id"}""")
                                            } else
                                                respond(
                                                    """{"documents":[{"id":"doc-id","category":"Bond confirmation"}]}""",
                                                )
                                        "/api/bonds/statement-items" ->
                                            if (request.method == HttpMethod.Post) {
                                                f.statementWrites++
                                                respond(
                                                    """{"rows":[{"state":"recorded"},{"state":"missing"}]}""",
                                                    if (f.failStatement) HttpStatusCode.ServiceUnavailable
                                                    else HttpStatusCode.OK,
                                                )
                                            } else respond("""{"items":[]}""")
                                        else -> respond("{}")
                                    }
                                }
                            },
                        ),
                    )
                },
            )
            .also { f.store.put("model", it) }
    }

    @Test
    fun selectionSignalsStartOnlyAfterPickingAndFireAgainForTheSameReceiptRetry() = runTest {
        val f = Fixture().apply { failParse = true }
        val m = model(f)
        try {
            advanceUntilIdle()
            val cancelledPicker =
                object : NativeActions {
                    override suspend fun pickPdf(onSelected: () -> Unit): ByteArray? = null

                    override suspend fun savePdf(fileName: String, bytes: ByteArray) = false

                    override fun openUrl(url: String) {}

                    override fun shareText(text: String) {}
                }
            m.importPurchasePdf(cancelledPicker, f.engine) {}
            advanceUntilIdle()
            assertEquals(0, m.importSelectionRevision)
            assertTrue(m.importHistory.isEmpty())
            m.importPurchasePdf(f.actions(), f.engine, targetPurchaseId = "pending-id") {}
            runCurrent()
            assertEquals(1, m.importSelectionRevision)
            assertEquals(ImportState.READING, m.activeImportReceipt()?.state)
            assertEquals("pending-id", m.activeImportReceipt()?.targetId)
            advanceUntilIdle()
            val receiptId = m.activeImportId!!
            f.failParse = false
            m.retryImport(receiptId, f.actions(), f.engine) {}
            runCurrent()
            assertEquals(2, m.importSelectionRevision)
            assertEquals(receiptId, m.activeImportId)
            advanceUntilIdle()
            assertEquals(ImportState.REVIEW, m.activeImportReceipt()?.state)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun aLostSaveResponseRetriesTheSameDocumentWithoutCreatingAnotherPurchase() = runTest {
        val f = Fixture().apply { lostResponse = true }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            assertEquals(ImportState.REVIEW, m.importHistory.single().state)
            val input = importedPurchaseInput(f.review)
            m.saveImportedPurchase(f.review, input, null) {}
            advanceUntilIdle()
            assertEquals(ImportState.FAILED, m.importHistory.single().state)
            assertEquals("doc-id", m.importHistory.single().documentId)
            assertEquals(1, f.writes)
            f.lostResponse = false
            m.saveImportedPurchase(f.review, input, null) {}
            advanceUntilIdle()
            assertEquals(1, f.uploads)
            assertEquals(1, f.writes)
            val receipt = m.importHistory.single()
            assertEquals(ImportState.EXISTS, receipt.state)
            assertEquals(ImportOutcome.PURCHASE, receipt.outcome)
            assertEquals("purchase-id", receipt.purchaseId)
            assertEquals(2, receipt.attempts)
            assertEquals(ImportState.FAILED, receipt.events.single().state)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun historySurvivesReopeningAndIsSeparatedByAccount() = runTest {
        val f = Fixture()
        var m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            m.saveImportedPurchase(f.review, importedPurchaseInput(f.review), null) {}
            advanceUntilIdle()
            f.store.clear()
            m = model(f)
            advanceUntilIdle()
            assertEquals(ImportState.SAVED, m.importHistory.single().state)
            assertEquals("doc-id", m.importHistory.single().documentId)
            f.store.clear()
            f.account = "bob"
            m = model(f)
            advanceUntilIdle()
            assertTrue(m.importHistory.isEmpty())
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun failedParsingKeepsItsErrorAndRetriesBytesWithoutAnotherPicker() = runTest {
        val f = Fixture().apply { failParse = true }
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            val id = m.importHistory.single().id
            m.error = null
            assertEquals("Could not read this PDF.", m.importHistory.single().error)
            f.failParse = false
            m.retryImport(id, f.actions(), f.engine) {}
            advanceUntilIdle()
            assertEquals(1, f.picks)
            assertEquals(id, m.importHistory.single().id)
            assertEquals(ImportState.REVIEW, m.importHistory.single().state)
            assertEquals(1, m.importHistory.single().events.size)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun resumedImportRejectsADifferentFileBeforeAnyUpload() = runTest {
        val f = Fixture().apply { failParse = true }
        var m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            val id = m.importHistory.single().id
            f.store.clear()
            m = model(f)
            advanceUntilIdle()
            f.failParse = false
            m.retryImport(id, f.actions(f.bytes + byteArrayOf(1)), f.engine) {}
            advanceUntilIdle()
            assertEquals(0, f.uploads)
            assertEquals("This is a different PDF. Start a new import for this file.", m.importHistory.single().error)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun statementRetryReusesItsPdfAndReconcilesRemindersWithoutCreatingPurchases() = runTest {
        val f = Fixture().apply { failStatement = true }
        f.review
            .put("kind", "statement")
            .put("toDate", "2026-10-23")
            .put("rows", JsonList(listOf(JsonRecord().put("kind", "bond"), JsonRecord().put("kind", "equity"))))
        val m = model(f)
        try {
            advanceUntilIdle()
            m.importPurchasePdf(f.actions(), f.engine) {}
            advanceUntilIdle()
            m.saveImportedStatement(f.review) {}
            advanceUntilIdle()
            assertEquals(ImportState.FAILED, m.importHistory.single().state)
            f.failStatement = false
            m.saveImportedStatement(f.review) {}
            advanceUntilIdle()
            assertEquals(1, f.uploads)
            assertEquals(2, f.statementWrites)
            assertEquals(0, f.writes)
            assertEquals(ImportOutcome.STATEMENT, m.importHistory.single().outcome)
            assertEquals(1, m.importHistory.single().recorded)
            assertEquals(1, m.importHistory.single().missing)
        } finally {
            f.store.clear()
            Dispatchers.resetMain()
        }
    }
}
