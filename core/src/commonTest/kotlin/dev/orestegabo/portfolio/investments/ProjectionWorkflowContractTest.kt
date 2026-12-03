package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** Synthetic monthly records freeze ordering and compatibility rules, not new financial policy. */
class ProjectionWorkflowContractTest {
    private fun assumptions(months: Int = 1): JsonRecord =
        JsonRecord()
            .put("horizonYears", months / 12.0)
            .put("startYear", 2026)
            .put("startMonth", 7)
            .put("tenorYears", 7)
            .put("allowedTenors", listOf(7))
            .put("annualCouponRate", .12)
            .put("couponPaymentsPerYear", 2)
            .put("monthlyContribution", 0)
            .put("purchaseMinimum", 100)
            .put("purchaseCharge", 3)
            .put("auctionFillRate", 1)
            .put("reinvestmentRate", 1)

    private fun startingLot(month: Int = 0, maturity: Int = 20): JsonRecord =
        JsonRecord()
            .put("id", "synthetic-lot")
            .put("purchaseMonth", month)
            .put("purchaseDate", "2026-06-01")
            .put("maturityMonth", maturity)
            .put("amount", 100)
            .put("cashCost", 90)
            .put("annualCouponRate", .12)
            .put("netAnnualCouponRate", .10)
            .put("couponFrequency", 2)
            .put("grossCouponAmount", 12)
            .put("netCouponAmount", 10)

    @Test
    fun couponsAndMaturityFundTheSameMonthsAuctionBeforeTheMaturingLotDisappears() = runTest {
        val lot =
            startingLot(maturity = 1)
                .put(
                    "couponSchedule",
                    listOf(JsonRecord().put("date", "2026-07-04").put("month", 1)),
                )
        val original = lot.toString()
        val row = InvestmentProjection.calculate(assumptions(), starting = listOf(lot)).single()
        assertEquals(100.0, row.getDouble("openingPortfolio"))
        assertEquals(10.0, row.getDouble("couponPayment"))
        assertEquals(100.0, row.getDouble("maturedPrincipal"))
        assertEquals(110.0, row.getDouble("availableCash"))
        assertEquals(100.0, row.getDouble("newBondPurchase"))
        assertEquals(3.0, row.getDouble("purchaseCharge"))
        assertEquals(10.0, row.getDouble("closingCashBalance"))
        assertEquals(100.0, row.getDouble("closingPortfolio"))
        assertEquals(93.0, row.getDouble("totalContributions"))
        assertEquals(1, row.getInt("activeBondCount"))
        assertEquals("2026-07-04", row.rows("couponPayments").single().text("couponDate"))
        assertEquals(original, lot.toString())
    }

    @Test
    fun futureActualLotsJoinBeforeOpeningPortfolioAndCountTheirCostOnlyOnce() = runTest {
        val rows =
            InvestmentProjection.calculate(
                assumptions(2).put("allowedTenors", listOf(999)),
                starting =
                    listOf(
                        startingLot(month = 1).put("cashCost", 105),
                        startingLot(month = 2).put("amount", 200).put("cashCost", 210),
                    ),
            )
        assertEquals(listOf(100.0, 300.0), rows.map { it.getDouble("openingPortfolio") })
        assertEquals(listOf(105.0, 210.0), rows.map { it.getDouble("realBondPurchase") })
        assertEquals(listOf(105.0, 315.0), rows.map { it.getDouble("totalContributions") })
        assertTrue(rows.all { it.getDouble("purchaseCharge") == 0.0 })
    }

    @Test
    fun anExplicitEmptyOrNullCouponScheduleSuppressesSyntheticFrequencyFallback() = runTest {
        val setup = assumptions(6).put("allowedTenors", listOf(999))
        val inferred = InvestmentProjection.calculate(setup, starting = listOf(startingLot()))
        assertEquals(10.0, inferred.last().getDouble("couponPayment"))
        assertFalse(inferred.last().rows("couponPayments").single().has("couponDate"))
        for (explicit in
            listOf(
                startingLot().put("couponSchedule", emptyList<JsonRecord>()),
                startingLot().put("couponSchedule", null),
            )) {
            val rows = InvestmentProjection.calculate(setup, starting = listOf(explicit))
            assertTrue(rows.all { it.getDouble("couponPayment") == 0.0 })
        }
    }

    @Test
    fun existingAuctionEpsilonAndChargeContributionAreNotReinterpretedAsCashDeductions() = runTest {
        // Characterization: the simulator's existing .001 bid offset also applies to fractional minima.
        val row =
            InvestmentProjection.calculate(
                    assumptions().put("monthlyContribution", 100).put("purchaseMinimum", 100.001),
                )
                .single()
        assertEquals(100.001, row.getDouble("intendedBondBid"))
        assertEquals(100.001, row.getDouble("newBondPurchase"))
        assertEquals(0.0, row.getDouble("closingCashBalance"))
        assertEquals(103.0, row.getDouble("totalContributions"))
        assertEquals(103.001, row.getJSONObject("newBondPurchaseLot").getDouble("cashCost"))
    }

    @Test
    fun monthlyDateProjectionKeepsItsExistingPermissiveDayAndMissingPurchaseRules() {
        // This month model is not a full document-date validator. Tightening it is a separate policy change.
        val purchase =
            JsonRecord()
                .put("id", "synthetic-purchase")
                .put("status", "active")
                .put("faceValue", 100)
                .put("couponRate", .12)
                .put("withholdingTaxRate", .05)
                .put("couponFrequency", 0)
                .put("purchaseDate", "unreadable")
                .put("maturityDate", "2027-01-99")
                .put("couponDates", listOf("2026-07-99", "2026-07-99", "bad", "2027-02-01"))
        val result = assertNotNull(InvestmentProjection.startingLot(purchase, assumptions()))
        assertEquals(0, result.getInt("purchaseMonth"))
        assertEquals(7, result.getInt("maturityMonth"))
        assertEquals(2.0, result.getDouble("couponFrequency"))
        assertEquals(listOf("2026-07-99", "2026-07-99"), result.rows("couponSchedule").map { it.text("date") })
        assertEquals(0.0, result.getDouble("cashCost"))
    }

    @Test
    fun summaryUsesEncounterOrderAndStrictCrossoverRatherThanSortingOrGreaterOrEqual() {
        val rows =
            listOf(
                JsonRecord()
                    .put("month", 18)
                    .put("totalAccountValue", 50_000_000)
                    .put("annualPassiveIncome", 1200)
                    .put("personalContribution", 100),
                JsonRecord()
                    .put("month", 2)
                    .put("totalAccountValue", 200_000_000)
                    .put("annualPassiveIncome", 1200.01)
                    .put("personalContribution", 100),
            )
        val summary = InvestmentProjection.summarize(rows)
        assertEquals(18, summary.getInt("milestone50m"))
        assertEquals(2, summary.getInt("milestone100m"))
        assertEquals(2, summary.getInt("milestone200m"))
        assertEquals(1, summary.getInt("passiveIncomeCrossoverYear"))
        val empty = InvestmentProjection.summarize(emptyList())
        assertEquals(0.0, empty.getDouble("finalAccountValue"))
        assertTrue(empty.isNull("milestone50m"))
        assertTrue(empty.isNull("passiveIncomeCrossoverYear"))
    }
}
