package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class InvestmentInsightBoundaryTest {
    private val today = LocalDate(2026, 12, 3)

    private fun bond(id: String = "bond"): JsonRecord =
        JsonRecord()
            .put("id", id)
            .put("bondName", "Synthetic bond")
            .put("status", "active")
            .put("currency", "RWF")
            .put("purchaseDate", "2026-01-01")
            .put("maturityDate", "2027-01-01")
            .put("faceValue", 100)
            .put("couponRate", 0)
            .put("withholdingTaxRate", .05)
            .put("couponFrequency", 2)
            .put("pricePercent", 100)
            .put("accruedInterestPaid", 0)
            .put("feesPaid", 0)

    @Test
    fun validCurrenciesKeepZeroBucketsWhenTheirOnlyPrincipalIsExactlyAtTheExclusiveEnd() {
        val result =
            PortfolioSnapshot(purchases = listOf(bond(), bond("usd").put("currency", "USD")))
                .bondCashFlowOutlook(today, monthCount = 1)
        assertEquals(LocalDate(2027, 1, 1), result.untilExclusive)
        assertEquals(listOf("RWF", "USD"), result.months.map { it.currency })
        assertTrue(result.months.all { it.flows.isEmpty() && it.principal == 0.0 && it.netCoupons == 0.0 })
        assertTrue(result.issues.isEmpty())
    }

    @Test
    fun principalSurvivesIncompleteCouponTermsAndIssuesKeepInputOrder() {
        val result =
            PortfolioSnapshot(
                    purchases =
                        listOf(
                            bond("coupon-broken").put("maturityDate", today.toString()).put("couponRate", "bad"),
                            bond("date-broken").put("purchaseDate", "bad"),
                            bond("future").put("purchaseDate", "2026-12-04").put("couponRate", "bad"),
                        ),
                )
                .bondCashFlowOutlook(today)
        assertEquals(listOf("coupon-broken", "date-broken"), result.issues.map { it.purchaseId })
        assertEquals(
            listOf(InsightIssueReason.INCOMPLETE_COUPON_TERMS, InsightIssueReason.INVALID_RECORD),
            result.issues.map { it.reason },
        )
        val flow = result.months.flatMap { it.flows }.single()
        assertEquals(BondCashFlowKind.PRINCIPAL, flow.kind)
        assertEquals(100.0, flow.amount)
    }

    @Test
    fun feeGroupsKeepCurrencyDateAndIdOrderingWithoutMutatingSourceRecords() {
        fun equity(id: String, date: String) =
            JsonRecord()
                .put("id", id)
                .put("status", "active")
                .put("currency", "RWF")
                .put("tradeDate", date)
                .put("grossConsideration", 100)
                .put("totalCharges", 1)
                .put("netAmountPayable", 101)
        val equities =
            listOf(
                equity("b", "2026-12-02"),
                equity("old", "2026-12-01"),
                equity("a", "2026-12-02"),
                equity("usd", "2026-12-02").put("currency", "USD"),
            )
        val originals = equities.map { it.toString() }
        val result = PortfolioSnapshot(holdings = equities).purchaseFeeAnalysis(today)
        assertEquals(listOf("RWF", "USD"), result.currencies.map { it.currency })
        assertEquals(listOf("a", "b", "old"), result.currencies.first().purchases.map { it.purchaseId })
        assertEquals(3.0, result.currencies.first().fees)
        assertEquals(originals, equities.map { it.toString() })
        assertTrue(result.issues.isEmpty())
    }
}
