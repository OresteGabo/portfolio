package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class InvestmentYearRecapTest {
    private val newYear = LocalDate(2027, 1, 1)

    @Test
    fun recapRequiresACompletedYearAndFullRecords() {
        assertNull(investmentYearRecap(PortfolioSnapshot(), LocalDate(2026, 12, 31), 2026, null, emptyMap()))
        assertNull(investmentYearRecap(PortfolioSnapshot(), newYear, 2028, null, emptyMap()))
        val incomplete =
            listOf(
                PortfolioSnapshot(recentPurchaseIds = emptySet()),
                PortfolioSnapshot(recentHoldingIds = emptySet()),
                PortfolioSnapshot(monthlyInvestmentTotals = emptyList()),
            )
        incomplete.forEach { snapshot ->
            assertNull(investmentYearRecap(snapshot, newYear, 2026, null, emptyMap()))
            assertNull(investmentYearToDateRecap(snapshot, newYear, InvestmentGoal()))
        }
        val finished = assertNotNull(investmentYearRecap(PortfolioSnapshot(), newYear, 2026, null, emptyMap()))
        assertEquals((1..12).map { LocalDate(2026, it, 1) }, finished.months.map { it.date })
        assertEquals(0.0, finished.invested)
        assertNull(finished.annualProgress)
        assertTrue(finished.months.all { it.target == null && it.remaining == null && !it.reached })
        assertFalse(assertNotNull(finished.purchases).hasActivity)
    }

    @Test
    fun yearToDatePreviewUsesTodaysActivityAndOnlyTheCurrentMonthlyTarget() {
        val today = LocalDate(2026, 2, 15)
        val snapshot =
            PortfolioSnapshot(
                purchases =
                    listOf(
                        treasury("2026-02-15", "active"),
                        treasury("2026-02-15", "submitted"),
                        treasury("2026-02-16", "active"),
                        treasury("2026-02-16", "submitted"),
                    ),
                holdings =
                    listOf(
                        rseShare("2026-01-03", "BOK", "Bank of Kigali", 100),
                        rseShare("2026-02-15", "BOK", "Bank of Kigali", 150),
                        rseShare("2026-02-16", "MTNR", "MTN Rwanda", 1000),
                        rseShare("2026-03-01", "MTNR", "MTN Rwanda", 1000),
                    ),
                shareOrders =
                    listOf(
                        pendingShare("2026-02-15", 90).put("ticker", "MTNR"),
                        pendingShare("2026-02-16", 200).put("ticker", "MTNR"),
                    ),
            )
        val monthlyGoal = InvestmentGoal(monthlyAmount = 250_000)
        val recap = assertNotNull(investmentYearToDateRecap(snapshot, today, monthlyGoal))
        assertEquals(2026, recap.year)
        assertEquals(listOf(LocalDate(2026, 1, 1), LocalDate(2026, 2, 1)), recap.months.map { it.date })
        assertEquals(listOf(null, 250_000L), recap.months.map { it.target })
        assertEquals(100_120.0, recap.confirmed)
        assertEquals(100_090.0, recap.pending)
        assertNull(recap.annualProgress)
        assertEquals(
            InvestmentRecapPurchases(1, 1, listOf(InvestmentRecapShareCompany("BOK", "Bank of Kigali", 2, 250.0)), 1),
            recap.purchases,
        )

        val yearlyGoal = monthlyGoal.copy(period = InvestmentGoalPeriod.YEARLY)
        val yearlyRecap = assertNotNull(investmentYearToDateRecap(snapshot, today, yearlyGoal))
        assertTrue(yearlyRecap.months.all { it.target == null })
        assertEquals(
            yearlyInvestmentProgress(snapshot, today.year, yearlyGoal.yearlyAmount, today),
            yearlyRecap.annualProgress,
        )
    }

    @Test
    fun onlyRecordedMonthlyTargetsCanBeReached() {
        val snapshot =
            PortfolioSnapshot(
                holdings = listOf(share("2026-01-01", 120), share("2026-02-01", 80), share("2026-03-01", 900)),
                shareOrders = listOf(pendingShare("2026-02-02", 20)),
            )
        val goal = InvestmentGoal(monthlyAmount = 100)
        val recap =
            assertNotNull(investmentYearRecap(snapshot, newYear, 2026, goal, mapOf(1 to 100L, 2 to 100L, 4 to 200L)))
        val january = recap.months[0]
        assertTrue(january.reached)
        assertTrue(january.confirmedReached)
        assertEquals(0.0, january.remaining)
        val february = recap.months[1]
        assertEquals(100.0, february.invested)
        assertTrue(february.reached)
        assertFalse(february.confirmedReached)
        assertNull(recap.months[2].target)
        assertFalse(recap.months[2].reached)
        assertEquals(200.0, recap.months[3].remaining)
        assertFalse(recap.months[3].reached)
        assertNull(recap.annualProgress)
    }

    @Test
    fun annualTargetUsesTheSameConfirmedAndPendingContributionRules() {
        val snapshot =
            PortfolioSnapshot(
                holdings =
                    listOf(
                        share("2025-12-31", 500),
                        share("2026-01-01", 110),
                        share("2026-12-31", 200, status = "sold"),
                        share("2026-03-01", 500, currency = "USD"),
                        share("2027-01-01", 500),
                    ),
                shareOrders = listOf(pendingShare("2026-12-31", 90), pendingShare("2027-01-01", 500)),
            )
        val goal = InvestmentGoal(yearlyAmount = 400, period = InvestmentGoalPeriod.YEARLY)
        val recap = assertNotNull(investmentYearRecap(snapshot, newYear, 2026, goal, emptyMap()))
        val progress = assertNotNull(recap.annualProgress)
        assertEquals(yearlyInvestmentProgress(snapshot, 2026, 400, newYear), progress)
        assertEquals(310.0, recap.confirmed)
        assertEquals(90.0, recap.pending)
        assertEquals(400.0, recap.invested)
        assertTrue(progress.achieved)
        assertTrue(recap.months.none { it.reached })
    }

    @Test
    fun purchasesCountTreasuryBondsAndOriginalRseSharesDuringTheYear() {
        val snapshot =
            PortfolioSnapshot(
                purchases =
                    listOf(
                        treasury("2026-01-01", "active"),
                        treasury("2026-12-31", "matured").put("market", "secondary"),
                        treasury("2026-03-01", "sold"),
                        treasury("2026-04-01", "submitted"),
                        treasury("2026-05-01", "cancelled"),
                        treasury("2026-05-02", "active").put("instrumentType", "corporate"),
                        treasury("2026-05-03", "active").put("issuer", "Other issuer"),
                        treasury("2026-05-04", "active").put("currency", "USD"),
                        treasury("2025-12-31", "active"),
                        treasury("2027-01-01", "active"),
                    ),
                holdings =
                    listOf(
                        rseShare("2026-01-01", "BOK", "BK", 100),
                        rseShare("2026-08-01", "bok", "Bank of Kigali", 150, status = "sold")
                            .put("remainingShares", 0)
                            .put("exchange", ""),
                        rseShare("2026-12-31", "BK", "", 50).put("isin", "RW000A1JCYA").put("exchange", ""),
                        rseShare("2026-05-01", "MTNR", "MTN Rwanda", 1000),
                        share("2026-05-02", 60).put("exchange", "RSE").put("ticker", "MTNR"),
                        rseShare("2026-05-03", "BOK", "Unrelated market", 400).put("exchange", "Other"),
                        rseShare("2026-05-04", "BOK", "", 400).put("currency", "USD"),
                        rseShare("2026-05-05", "BOK", "", 400, status = "cancelled"),
                        rseShare("2025-12-31", "BOK", "", 400),
                        rseShare("2027-01-01", "BOK", "", 400),
                    ),
                shareOrders =
                    listOf(
                        pendingShare("2026-06-02", 20).put("ticker", "MTNR"),
                        pendingShare("2026-06-03", 20).put("ticker", "MTNR").put("status", "executed"),
                        pendingShare("2026-06-04", 20).put("ticker", "MTNR").put("exchange", "Other"),
                        pendingShare("2027-01-01", 20).put("ticker", "MTNR"),
                    ),
            )
        val recap = assertNotNull(investmentYearRecap(snapshot, newYear, 2026, null, emptyMap()))
        assertEquals(
            InvestmentRecapPurchases(
                treasuryBondPurchases = 3,
                pendingTreasuryBondApplications = 1,
                shareCompanies =
                    listOf(
                        InvestmentRecapShareCompany("BOK", "Bank of Kigali", 3, 300.0),
                        InvestmentRecapShareCompany("MTNR", "MTN Rwanda", 2, null),
                    ),
                pendingShareOrders = 1,
            ),
            recap.purchases,
        )
        assertTrue(assertNotNull(recap.purchases).hasActivity)
    }

    private fun share(date: String, amount: Int, currency: String = "RWF", status: String = "active") =
        JsonRecord()
            .put("tradeDate", date)
            .put("netAmountPayable", amount)
            .put("currency", currency)
            .put("status", status)

    private fun pendingShare(date: String, amount: Int) =
        JsonRecord()
            .put("status", "pending")
            .put("currency", "RWF")
            .put("requestDate", date)
            .put("estimatedTotal", amount)

    private fun treasury(date: String, status: String) =
        JsonRecord()
            .put("purchaseDate", date)
            .put("issuer", "Government of Rwanda")
            .put("instrumentType", "treasury")
            .put("currency", "RWF")
            .put("status", status)
            .put("faceValue", 100_000)

    private fun rseShare(date: String, ticker: String, companyName: String, quantity: Int, status: String = "active") =
        share(date, 60, status = status)
            .put("ticker", ticker)
            .put("securityName", companyName)
            .put("shares", quantity)
            .put("exchange", "RSE")
}
