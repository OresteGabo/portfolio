@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlin.test.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*

/** Synthetic import writes exercise retry and completion ordering without a ViewModel or live account. */
class ImportedPurchaseCommitTest {
    private data class Request(val path: String, val method: String, val body: JsonRecord?)

    private class Fixture(private val scope: TestScope) : PortfolioImportHost {
        override var portfolio = PortfolioSnapshot()
        override val documents
            get() = portfolio.documents

        override var shareOrders = emptyList<JsonRecord>()
        override val statementItems = emptyList<JsonRecord>()
        override val canPublishPublicData = false
        val requests = mutableListOf<Request>()
        val events = mutableListOf<String>()
        var holdings = emptyList<JsonRecord>()
        var purchases = emptyList<JsonRecord>()
        var failure: Throwable? = null
        var refreshFailure: Throwable? = null
        var uploadResult = JsonRecord().put("documentId", "evidence")
        var writeResponse = JsonRecord().put("holding", JsonRecord().put("id", "saved"))
        var write: (Request) -> JsonRecord = { writeResponse }
        override val api =
            object : PortfolioDataApi {
                override suspend fun request(path: String, method: String, body: JsonRecord?): JsonRecord {
                    val request = Request(path, method, body)
                    requests += request
                    return when {
                        path == "/api/bonds/documents" && method == "GET" -> JsonRecord().put("documents", JsonList())
                        path == "/api/bonds/documents" && method == "POST" -> uploadResult
                        path == "/api/bonds/equities" && method == "GET" ->
                            JsonRecord().put("holdings", JsonList(holdings))
                        path == "/api/bonds/purchases" && method == "GET" ->
                            JsonRecord().put("purchases", JsonList(purchases))
                        else -> write(request)
                    }
                }

                override suspend fun bytes(path: String, method: String, body: JsonRecord?): ByteArray =
                    error("No existing PDF")
            }

        override fun action(block: suspend () -> Unit) {
            failure = null
            scope.launch {
                try {
                    block()
                } catch (error: Throwable) {
                    failure = error
                }
            }
        }

        override suspend fun refreshAfterWrite(success: String) {
            events += "refresh:$success"
            refreshFailure?.let { throw it }
        }

        val imports =
            PortfolioImports(
                    object : ServerSettings {
                        override fun readOrigin(): String? = null

                        override fun writeOrigin(origin: String) {}
                    },
                    StandardTestDispatcher(scope.testScheduler),
                    this,
                )
                .also { it.attach("synthetic|investor") }

        fun select(review: JsonRecord) {
            val actions =
                object : NativeActions {
                    override suspend fun pickPdf(onSelected: () -> Unit): ByteArray {
                        onSelected()
                        return "%PDF-1.7\nsynthetic contract\n%%EOF".encodeToByteArray()
                    }

                    override suspend fun savePdf(fileName: String, bytes: ByteArray) = false

                    override fun openUrl(url: String) {}

                    override fun shareText(text: String) {}
                }
            val engine =
                object : InvestmentEngine {
                    override var onProgress: (String) -> Unit = {}

                    override suspend fun run(command: String, payload: JsonRecord, pdf: ByteArray?) = review

                    override fun cancel() {}

                    override fun destroy() {}
                }
            imports.importPurchasePdf(actions, engine) {}
        }

        val uploads
            get() = requests.count { it.path == "/api/bonds/documents" && it.method == "POST" }

        val writes
            get() = requests.filter { it.path != "/api/bonds/documents" && it.method != "GET" }
    }

    private fun purchase() =
        JsonRecord()
            .put("securityName", "Synthetic company")
            .put("ticker", "BOK")
            .put("currency", "RWF")
            .put("shares", 1000)
            .put("pricePerShare", 720)
            .put("netAmountPayable", 732312)
            .put("tradeDate", "2026-11-18")
            .put("contractNote", "SYNTHETIC-001")
            .put("broker", "Synthetic broker")

    private fun review(fields: JsonRecord = purchase()) =
        JsonRecord().put("kind", "equity").put("fields", fields).put("missingFields", JsonList())

    private fun correctablePurchase() =
        purchase()
            .put("isin", "RW000A1JCYA5")
            .put("exchange", "RSE")
            .put("settlementDate", "2026-11-20")
            .put("brokerageCommission", 10800)

    @Test
    fun revisedContractUpdatesChosenHoldingAndSendsReviewedSnapshotWithoutDeletingEvidence() = runTest {
        val f = Fixture(this)
        val saved =
            correctablePurchase().put("id", "existing").put("contractDocumentId", "old-pdf").put("notes", "Keep notes")
        val body = correctablePurchase().put("settlementDate", "2026-11-23").put("brokerageCommission", 10799.99)
        val review = review(body)
        f.holdings = listOf(saved)
        f.select(review)
        advanceUntilIdle()
        f.writeResponse = JsonRecord().put("holding", JsonRecord(body.toString()).put("id", "existing"))
        f.imports.saveImportedPurchase(review, body, "existing", {}, expectedShare = saved)
        advanceUntilIdle()
        assertNull(f.failure)
        val write = f.writes.single()
        assertEquals("/api/bonds/equities/existing", write.path)
        assertEquals("PUT", write.method)
        assertEquals(saved.toString(), write.body?.getJSONObject("expected")?.toString())
        assertEquals("evidence", write.body?.getJSONObject("purchase")?.text("contractDocumentId"))
        assertEquals("existing", f.imports.activeImportReceipt()?.purchaseId)
        assertTrue(f.requests.none { it.method == "DELETE" })
    }

    @Test
    fun correctionRetryAfterLostResponseDoesNotWriteTwiceOrOverwriteNewerChanges() = runTest {
        val f = Fixture(this)
        val saved = correctablePurchase().put("id", "existing").put("contractDocumentId", "old-pdf")
        val body = correctablePurchase().put("settlementDate", "2026-11-23")
        val review = review(body)
        f.holdings = listOf(saved)
        f.select(review)
        advanceUntilIdle()
        f.write = {
            f.holdings = listOf(JsonRecord(body.toString()).put("id", "existing").put("contractDocumentId", "evidence"))
            error("synthetic lost update response")
        }
        f.imports.saveImportedPurchase(review, body, "existing", {}, expectedShare = saved)
        advanceUntilIdle()
        assertNotNull(f.failure)
        f.imports.saveImportedPurchase(review, body, "existing", {}, expectedShare = saved)
        advanceUntilIdle()
        assertNull(f.failure)
        assertEquals(1, f.uploads)
        assertEquals(1, f.writes.size)
        assertEquals(ImportState.SAVED, f.imports.activeImportReceipt()?.state)
    }

    @Test
    fun staleCorrectionIsRejectedAndChangedTradeDateDoesNotCreateAnotherPurchase() = runTest {
        for (explicit in listOf(false, true)) {
            val f = Fixture(this)
            val saved = correctablePurchase().put("id", "existing").put("contractDocumentId", "old-pdf")
            val body = correctablePurchase().put("tradeDate", "2026-11-19")
            val review = review(body)
            f.holdings = listOf(saved)
            f.select(review)
            advanceUntilIdle()
            if (explicit) f.holdings = listOf(JsonRecord(saved.toString()).put("settlementDate", "2026-11-25"))
            f.imports.saveImportedPurchase(
                review,
                body,
                if (explicit) "existing" else null,
                {},
                expectedShare = if (explicit) saved else null,
            )
            advanceUntilIdle()
            assertNotNull(f.failure)
            assertTrue(f.writes.isEmpty())
            assertSame(review, f.imports.currentImportReview())
        }
    }

    @Test
    fun failedPendingConfirmationCanBeChangedToASeparatePurchaseWithoutReusingTheOldChoice() = runTest {
        val f = Fixture(this)
        val body = purchase()
        val review = review(body)
        f.shareOrders =
            listOf(
                JsonRecord(body.toString())
                    .put("id", "pending")
                    .put("status", "pending")
                    .put("requestDate", "2026-10-01")
                    .put("version", 1),
            )
        f.select(review)
        advanceUntilIdle()
        f.write = { error("synthetic confirmation failure") }
        f.imports.saveImportedPurchase(review, body, null, {}, selectedPendingOrderId = "pending")
        advanceUntilIdle()
        assertNotNull(f.failure)
        f.write = { f.writeResponse }
        f.imports.saveImportedPurchase(review, body, null, {}, clearShareOrderSelection = true)
        advanceUntilIdle()
        assertNull(f.failure)
        assertEquals(listOf("/api/bonds/share-orders/pending/confirm", "/api/bonds/equities"), f.writes.map { it.path })
        assertEquals(1, f.uploads)
        assertEquals("", review.text("pendingOrderId"))
    }

    @Test
    fun reportIdentityAlsoPreventsANewPurchaseWhenItsContractReferenceWasCorrected() = runTest {
        val f = Fixture(this)
        val saved =
            correctablePurchase()
                .put("id", "existing")
                .put("contractDocumentId", "old-pdf")
                .put("tradeReportId", "R/123")
        val body = correctablePurchase().put("contractNote", "REISSUED").put("tradeReportId", "R/123")
        val review = review(body)
        f.holdings = listOf(saved)
        f.select(review)
        advanceUntilIdle()
        f.imports.saveImportedPurchase(review, body, null, {})
        advanceUntilIdle()
        assertNotNull(f.failure)
        assertTrue(f.writes.isEmpty())
    }

    @Test
    fun completionPublishesReceiptAndReleasesReviewBeforeRefreshEvenWhenRefreshFails() = runTest {
        val f = Fixture(this)
        val body = purchase()
        val original = body.toString()
        val review = review(body)
        f.select(review)
        advanceUntilIdle()
        f.refreshFailure = IllegalStateException("synthetic refresh failure")
        f.imports.saveImportedPurchase(
            review,
            body,
            null,
            completed = {
                assertEquals(ImportState.SAVED, f.imports.activeImportReceipt()?.state)
                assertEquals("evidence", f.imports.activeImportReceipt()?.documentId)
                assertEquals("saved", f.imports.activeImportReceipt()?.purchaseId)
                assertNull(f.imports.currentImportReview())
                f.events += "completed"
            },
        )
        advanceUntilIdle()
        assertSame(f.refreshFailure, f.failure)
        assertEquals(listOf("completed", "refresh:Purchase and PDF saved."), f.events)
        assertEquals(ImportState.SAVED, f.imports.activeImportReceipt()?.state)
        assertNull(f.imports.pdfImportProgress)
        assertEquals(original, body.toString())
        assertEquals("evidence", f.writes.single().body?.text("contractDocumentId"))
    }

    @Test
    fun retryAfterLostWriteResponseReusesMatchingHoldingWithoutRepeatingUploadOrWrite() = runTest {
        val f = Fixture(this)
        val body = purchase()
        val review = review(body)
        f.select(review)
        advanceUntilIdle()
        f.write = {
            f.holdings = listOf(JsonRecord(body.toString()).put("id", "existing").put("contractDocumentId", "evidence"))
            error("synthetic lost response")
        }
        f.imports.saveImportedPurchase(review, body, null, completed = { fail("First write response is lost") })
        advanceUntilIdle()
        assertNotNull(f.failure)
        assertSame(review, f.imports.currentImportReview())
        assertEquals("evidence", f.imports.activeImportReceipt()?.documentId)
        f.imports.saveImportedPurchase(review, body, null, completed = { f.events += "completed" })
        advanceUntilIdle()
        assertNull(f.failure)
        assertEquals(1, f.uploads)
        assertEquals(1, f.writes.size)
        assertEquals("existing", f.imports.activeImportReceipt()?.purchaseId)
        assertEquals(ImportState.SAVED, f.imports.activeImportReceipt()?.state)
    }

    @Test
    fun conflictingOrAmbiguousSavedHoldingsBlockWritesAfterUploadAndKeepTheReview() = runTest {
        for (ambiguous in listOf(false, true)) {
            val f = Fixture(this)
            val body = purchase()
            val review = review(body)
            f.select(review)
            advanceUntilIdle()
            val saved = JsonRecord(body.toString()).put("id", "existing").put("contractDocumentId", "other")
            f.holdings = if (ambiguous) listOf(saved, saved) else listOf(saved.put("netAmountPayable", 1))
            f.imports.saveImportedPurchase(
                review,
                body,
                null,
                completed = { fail("Conflicting write must not complete") },
            )
            advanceUntilIdle()
            assertEquals(
                if (ambiguous) "This import may already be saved. Check your portfolio before trying again."
                else "The saved purchase differs from this PDF. Review your portfolio before importing again.",
                f.failure?.message,
            )
            assertEquals(1, f.uploads)
            assertTrue(f.writes.isEmpty())
            assertSame(review, f.imports.currentImportReview())
            assertNull(f.imports.pdfImportProgress)
        }
    }

    @Test
    fun selectedPendingOrderStillChecksSavedHoldingBeforeConfirmingAndUsesItsVersion() = runTest {
        val f = Fixture(this)
        val body = purchase()
        val review = review(body)
        f.shareOrders =
            listOf(
                JsonRecord(body.toString())
                    .put("id", "pending")
                    .put("status", "pending")
                    .put("requestDate", "2026-11-01")
                    .put("version", 7),
            )
        f.select(review)
        advanceUntilIdle()
        f.holdings = listOf(JsonRecord(body.toString()).put("id", "existing").put("contractDocumentId", "evidence"))
        f.imports.saveImportedPurchase(review, body, null, {}, selectedPendingOrderId = "pending")
        advanceUntilIdle()
        assertNull(f.failure)
        val write = f.writes.single()
        assertEquals("/api/bonds/share-orders/pending/confirm", write.path)
        assertEquals("POST", write.method)
        assertEquals(7, write.body?.optInt("version"))
        assertEquals("evidence", write.body?.optJSONObject("purchase")?.text("contractDocumentId"))
        assertTrue(f.requests.indexOfFirst { it.path == "/api/bonds/equities" } < f.requests.indexOf(write))
    }

    @Test
    fun explicitBondTargetUsesPutAndWinsOverReturnedPurchaseIdentifiers() = runTest {
        val f = Fixture(this)
        val body =
            purchase()
                .put("bondName", "Synthetic treasury")
                .put("issuer", "Government of Rwanda")
                .put("purchaseDate", "2026-11-18")
        val review = review(body).put("kind", "bond")
        f.select(review)
        advanceUntilIdle()
        f.writeResponse = JsonRecord().put("id", "root").put("purchase", JsonRecord().put("id", "nested"))
        f.imports.saveImportedPurchase(review, body, "selected-target", completed = {})
        advanceUntilIdle()
        assertNull(f.failure)
        val write = f.writes.single()
        assertEquals("/api/bonds/purchases/selected-target", write.path)
        assertEquals("PUT", write.method)
        assertEquals("evidence", write.body?.text("confirmationDocumentId"))
        assertFalse(write.body!!.has("contractDocumentId"))
        assertEquals("selected-target", f.imports.activeImportReceipt()?.purchaseId)
    }

    @Test
    fun emptyNestedPurchaseIdKeepsExistingResponsePrecedence() = runTest {
        val f = Fixture(this)
        val body = purchase()
        val review = review(body)
        f.select(review)
        advanceUntilIdle()
        f.writeResponse = JsonRecord().put("id", "root").put("holding", JsonRecord())
        f.imports.saveImportedPurchase(review, body, null, completed = {})
        advanceUntilIdle()
        assertNull(f.failure)
        assertEquals("", f.imports.activeImportReceipt()?.purchaseId)
    }

    @Test
    fun uploadWithoutDocumentIdDoesNotWriteOrCompleteAndKeepsTheSelectedPdfForRetry() = runTest {
        val f = Fixture(this)
        val body = purchase()
        val review = review(body)
        f.select(review)
        advanceUntilIdle()
        f.uploadResult = JsonRecord()
        f.imports.saveImportedPurchase(review, body, null, completed = { fail("Upload did not return evidence") })
        advanceUntilIdle()
        assertEquals("The PDF could not be saved. Try again.", f.failure?.message)
        assertTrue(f.writes.isEmpty())
        assertEquals("", f.imports.activeImportReceipt()?.documentId)
        assertSame(review, f.imports.currentImportReview())
        assertNull(f.imports.pdfImportProgress)
        f.uploadResult = JsonRecord().put("documentId", "evidence")
        f.imports.saveImportedPurchase(review, body, null, completed = {})
        advanceUntilIdle()
        assertNull(f.failure)
        assertEquals(2, f.uploads)
        assertEquals(ImportState.SAVED, f.imports.activeImportReceipt()?.state)
    }

    @Test
    fun statementUploadKeepsPrivateMetadataAndRecordedCountsBeforeCompletion() = runTest {
        val f = Fixture(this)
        val review =
            JsonRecord()
                .put("kind", "statement")
                .put("toDate", "2026-11-30")
                .put("rows", JsonList(listOf(JsonRecord().put("id", "synthetic-row"))))
        f.select(review)
        advanceUntilIdle()
        f.writeResponse =
            JsonRecord()
                .put(
                    "rows",
                    JsonList(
                        listOf(
                            JsonRecord().put("state", "recorded"),
                            JsonRecord().put("state", "review-required"),
                        ),
                    ),
                )
        f.imports.saveImportedStatement(review) {
            assertNull(f.imports.currentImportReview())
            assertEquals(1, f.imports.activeImportReceipt()?.recorded)
            assertEquals(1, f.imports.activeImportReceipt()?.missing)
            f.events += "completed"
        }
        advanceUntilIdle()
        assertNull(f.failure)
        val metadata =
            f.requests
                .single { it.path == "/api/bonds/documents" && it.method == "POST" }
                .body!!
                .getJSONObject("metadata")
        assertEquals("BK Capital statement", metadata.text("label"))
        assertEquals("Statement", metadata.text("category"))
        assertEquals("2026-11-30", metadata.text("documentDate"))
        assertFalse(metadata.has("visibility"))
        assertEquals(listOf("completed", "refresh:Statement PDF saved and records checked."), f.events)
    }
}
