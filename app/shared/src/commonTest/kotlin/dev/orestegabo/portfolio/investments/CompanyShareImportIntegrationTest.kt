@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.fail
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/** Company identity must survive the shared review, matching and retry boundaries on both platforms. */
class CompanyShareImportIntegrationTest {
    private data class Company(val ticker: String, val isin: String, val name: String)

    private val companies =
        listOf(
            Company("BOK", "RW000A1JCYA5", "BANK OF KIGALI GROUP PLC"),
            Company("IMR", "RW000A2DN989", "I&M BANK RWANDA PLC"),
            Company("BLR", "RW000A1H63N6", "BRALIRWA PLC"),
            Company("CMR", "RW000A2QAPH5", "CIMERWA PLC"),
            Company("KCB", "KE0000000315", "KCB GROUP PLC"),
            Company("NMG", "KE0000000380", "NATION MEDIA GROUP PLC"),
            Company("USL", "KE0000000489", "UCHUMI SUPERMARKETS PLC"),
            Company("EQTY", "KE0000000554", "EQUITY GROUP HOLDINGS PLC"),
            Company("RHB", "ZAE000244737", "RH BOPHELO PLC"),
            Company("MTNR", "RW000A3CNNB4", "MTN RWANDACELL PLC"),
        )

    private fun contract(company: Company) =
        """
        BK CAPITAL
        EQUITY PURCHASE CONTRACT NOTE : SYNTHETIC-COMPANY#01
        Trade Date : 02-Dec-2026 Security Name : ${company.name}
        Settlement Date : 04-Dec-2026 ISIN Code : ${company.isin}
        No. of Shares : 100
        Exchange : RSE Price : 100.00
        Gross Consideration 100 @ 100.00 10,000.00
        Brokerage Commission 1.5000% 150.00
        RSE Transaction Fee 0.1400% 14.00
        CSD Transaction Levy 0.0500% 5.00
        CMA Transaction Fee 0.0200% 2.00
        Total Charges 171.00
        NET AMOUNT PAYABLE 10,171.00
        All figures are in RWF
    """
            .trimIndent()

    private suspend fun TestScope.readReview(company: Company): JsonRecord {
        val bytes = "%PDF-1.7\nsynthetic ${company.ticker} contract\n%%EOF".encodeToByteArray()
        val picker =
            object : PdfPicker {
                override suspend fun pickPdf(onSelected: () -> Unit): ByteArray {
                    onSelected()
                    return bytes
                }
            }
        val engine = KotlinInvestmentEngine { selected, _ ->
            assertContentEquals(bytes, selected)
            contract(company) to false
        }
        try {
            return assertNotNull(
                readPurchasePdf(picker, engine, timeSource = testScheduler.timeSource),
                company.ticker,
            )
        } finally {
            engine.destroy()
        }
    }

    @Test
    fun everyListedCompanyProducesASaveableReviewAndMatchesOnlyItsOwnPendingOrder() = runTest {
        val orders = companies.map { company ->
            JsonRecord()
                .put("id", "pending-${company.ticker}")
                .put("ticker", company.ticker)
                .put("currency", "RWF")
                .put("status", "pending")
                .put("shares", 100)
                .put("pricePerShare", 100)
                .put("requestDate", "2026-12-01")
        }

        for (company in companies) {
            val review = readReview(company)
            assertEquals("equity", review.text("kind"), company.ticker)
            assertEquals(0, review.getJSONArray("missingFields").length(), company.ticker)
            assertEquals(0, review.getJSONArray("warnings").length(), company.ticker)
            val purchase = importedPurchaseInput(review)
            assertEquals(company.ticker, purchase.text("ticker"))
            assertEquals(company.isin, purchase.text("isin"))
            assertEquals(company.name, purchase.text("securityName"))
            assertEquals("RSE", purchase.text("exchange"))
            assertEquals("RWF", purchase.text("currency"))
            assertEquals(100.0, purchase.optDouble("shares"))
            assertEquals(100.0, purchase.optDouble("pricePerShare"))
            assertEquals(171.0, purchase.optDouble("totalCharges"))
            assertEquals(10_171.0, purchase.optDouble("netAmountPayable"))
            assertEquals("2026-12-02", purchase.text("tradeDate"))
            assertEquals("2026-12-04", purchase.text("settlementDate"))
            assertEquals(
                listOf("pending-${company.ticker}"),
                matchingPendingShareOrders(review, orders).map { it.text("id") },
                company.ticker,
            )
            assertFalse(review.has("pendingOrderId"))
        }
    }

    @Test
    fun eachCompanySavesSeparatelyAndRetryDoesNotCreateDuplicatePurchases() = runTest {
        val reviews = companies.map { company -> company to readReview(company) }
        // Every purchase intentionally shares its reference, dates and amounts. Company identity must isolate writes.
        val holdings = mutableListOf<JsonRecord>()
        val requests = mutableListOf<String>()
        val api =
            object : PortfolioDataApi {
                override suspend fun request(path: String, method: String, body: JsonRecord?): JsonRecord {
                    requests += "$method $path"
                    assertEquals("/api/bonds/equities", path)
                    return when (method) {
                        "GET" -> {
                            assertNull(body)
                            JsonRecord().put("holdings", JsonList(holdings))
                        }
                        "POST" -> {
                            val purchase = JsonRecord(assertNotNull(body).toString())
                            val ticker = purchase.text("ticker")
                            assertEquals("evidence-$ticker", purchase.text("contractDocumentId"))
                            purchase.put("id", "saved-$ticker")
                            holdings += purchase
                            JsonRecord().put("holding", purchase)
                        }
                        else -> fail("Unexpected purchase operation: $method")
                    }
                }

                override suspend fun bytes(path: String, method: String, body: JsonRecord?): ByteArray =
                    fail("Purchase recording does not acquire or upload another PDF")
            }

        for ((company, review) in reviews) {
            val writer = ImportedPurchaseWriter({ api }, { "evidence-${company.ticker}" })
            val saved =
                writer.save(
                    review,
                    importedPurchaseInput(review),
                    null,
                    bond = false,
                    reusingDocument = false,
                    pendingOrderId = "",
                )
            assertEquals("saved-${company.ticker}", saved)
        }
        assertEquals(companies.map { it.ticker }, holdings.map { it.text("ticker") })
        val initialWrites = requests.count { it.startsWith("POST ") }
        assertEquals(companies.size, initialWrites)

        for ((company, review) in reviews) {
            val purchase = importedPurchaseInput(review)
            val original = purchase.toString()
            val writer = ImportedPurchaseWriter({ api }, { "evidence-${company.ticker}" })
            val saved = writer.save(review, purchase, null, bond = false, reusingDocument = true, pendingOrderId = "")
            assertEquals("saved-${company.ticker}", saved)
            assertEquals(original, purchase.toString())
        }
        assertEquals(initialWrites, requests.count { it.startsWith("POST ") }, "Retries must not create more holdings")
        assertEquals(companies.size, holdings.size)
        assertEquals(List(companies.size) { "GET /api/bonds/equities" }, requests.takeLast(companies.size))
    }
}
