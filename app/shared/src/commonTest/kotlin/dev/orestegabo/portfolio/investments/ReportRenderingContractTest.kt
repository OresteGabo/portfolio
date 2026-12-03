package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals

/** Fixed synthetic inputs protect complete PDF layout, wording and attached JSON during decomposition. */
class ReportRenderingContractTest {
    @Test
    fun completeReportBytesRetainTheirEstablishedEnglishFrenchAndGoalVariants() {
        val actual = linkedMapOf<String, String>()
        for (language in listOf("en", "fr")) {
            for (period in InvestmentGoalPeriod.entries) {
                val data =
                    reportFixture(language)
                        .copy(
                            investmentGoal =
                                InvestmentGoal(period = period, monthlyAmount = 300_000, yearlyAmount = 5_000_000),
                            couponReceipts =
                                listOf(
                                    JsonRecord()
                                        .put("purchaseId", "bond-1")
                                        .put("currency", "RWF")
                                        .put("dueDate", "2025-08-15")
                                        .put("amount", 7125.5)
                                        .put("received", true)
                                        .put("method", "manual"),
                                    JsonRecord()
                                        .put("purchaseId", "bond-2")
                                        .put("currency", "RWF")
                                        .put("dueDate", "2026-08-15")
                                        .put("amount", 1234)
                                        .put("received", true)
                                        .put("method", "automatic"),
                                ),
                            ledgerEntries =
                                listOf(
                                    JsonRecord()
                                        .put("kind", "deposit")
                                        .put("currency", "RWF")
                                        .put("date", "2025-01-01")
                                        .put("amount", 100_000),
                                    JsonRecord()
                                        .put("kind", "withdrawal")
                                        .put("currency", "USD")
                                        .put("date", "2025-12-31")
                                        .put("amount", 12.345),
                                    JsonRecord()
                                        .put("kind", "sale")
                                        .put("holdingId", "a")
                                        .put("currency", "RWF")
                                        .put("date", "2026-01-01")
                                        .put("shares", 100)
                                        .put("amount", 29999.99)
                                        .put("allocatedCost", 31000)
                                        .put("realizedGain", -1000.01),
                                ),
                        )
                actual["portfolio-$language-${period.key}"] = importPdfDigest(generatePortfolioReport(data))
                actual["annual-$language-${period.key}"] = importPdfDigest(generateAnnualReport(data, 2025))
            }
        }
        // Captured from the existing renderer before decomposition; never update these to hide a diff.
        val expected =
            mapOf(
                "portfolio-en-monthly" to "525148c4266d06ae3db56d6b42e3cf581bd98e7aaa0f81facda7b767f50f4eb4",
                "annual-en-monthly" to "be5e8c883245e36c118aef4992ad2da196de556e8369f1dd2def787509153eac",
                "portfolio-en-yearly" to "11854abf1f86358884a7cc393dff1b098c2451fe08c9b18d147c7ac6d27d5bfe",
                "annual-en-yearly" to "f921b94fe157c32d3bcd28fa608d6ff7955c2d8140c11a47b17b5e839fffb473",
                "portfolio-fr-monthly" to "be91ef274ff2d31994c2c7b7692c8e23fe3c88254f5684fe220587b826dd47f7",
                "annual-fr-monthly" to "c8b69c726ca3aa3eb7924ec775be0bdcc37f195e215afbf9b42d0e99be3a47a6",
                "portfolio-fr-yearly" to "e7740d085c9c0372f25883ecddf0feffdf8a28f6746d24b52de433ef6409aca5",
                "annual-fr-yearly" to "5f2be69783a7d0f4219c0e0ffa174e2f7127f9751d3fd0110c7454003f55cbfd",
            )
        assertEquals(expected, actual)
    }
}
