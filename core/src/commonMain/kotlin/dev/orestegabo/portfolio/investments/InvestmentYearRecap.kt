package dev.orestegabo.portfolio.investments

import kotlinx.datetime.LocalDate

data class InvestmentRecapMonth(val date: LocalDate, val confirmed: Double, val pending: Double, val target: Long?) {
    private val progress = target?.let { MonthlyInvestmentProgress(date, it, confirmed, pending) }

    val invested = decimalAmount(emptyList(), addends = listOf(confirmed, pending))
    val remaining = progress?.remaining

    /** Preserve goal progress that includes pending contributions alongside confirmed achievement. */
    val reached = progress?.achieved == true
    val confirmedReached = target?.let { confirmed >= it } == true
}

data class InvestmentYearRecap(
    val year: Int,
    val goal: InvestmentGoal?,
    val months: List<InvestmentRecapMonth>,
    val purchases: InvestmentRecapPurchases? = null,
) {
    val confirmed = decimalAmount(emptyList(), addends = months.map { it.confirmed })
    val pending = decimalAmount(emptyList(), addends = months.map { it.pending })
    val invested = decimalAmount(emptyList(), addends = listOf(confirmed, pending))

    val annualProgress: MonthlyInvestmentProgress? =
        goal
            ?.takeIf { it.period == InvestmentGoalPeriod.YEARLY }
            ?.let {
                MonthlyInvestmentProgress(LocalDate(year, 1, 1), it.yearlyAmount, confirmed, pending)
            }
}

/** Review a finished Rwanda calendar year using full investment rows and only recorded targets. */
fun investmentYearRecap(
    snapshot: PortfolioSnapshot,
    today: LocalDate,
    year: Int,
    goal: InvestmentGoal?,
    monthlyTargets: Map<Int, Long>,
): InvestmentYearRecap? {
    if (year >= today.year || !snapshot.hasCompleteRecapHistory()) return null
    return investmentRecapThrough(snapshot, LocalDate(year, 12, 31), goal, monthlyTargets)
}

/** Preview the current Rwanda calendar year through the supplied date using the active goal. */
fun investmentYearToDateRecap(
    snapshot: PortfolioSnapshot,
    today: LocalDate,
    currentGoal: InvestmentGoal,
): InvestmentYearRecap? {
    if (!snapshot.hasCompleteRecapHistory()) return null
    val monthlyTargets =
        if (currentGoal.period == InvestmentGoalPeriod.MONTHLY)
            mapOf(today.month.ordinal + 1 to currentGoal.monthlyAmount)
        else emptyMap()
    return investmentRecapThrough(snapshot, today, currentGoal, monthlyTargets)
}

private fun PortfolioSnapshot.hasCompleteRecapHistory(): Boolean =
    recentPurchaseIds == null && recentHoldingIds == null && monthlyInvestmentTotals == null

private fun investmentRecapThrough(
    snapshot: PortfolioSnapshot,
    through: LocalDate,
    goal: InvestmentGoal?,
    monthlyTargets: Map<Int, Long>,
): InvestmentYearRecap? {
    val months =
        (1..through.month.ordinal + 1).map { month ->
            val date = LocalDate(through.year, month, 1)
            val target = monthlyTargets[month]?.takeIf(::validInvestmentTarget)
            // The contribution calculation is independent of its required target argument.
            val progress =
                monthlyInvestmentProgress(snapshot, date, target ?: DEFAULT_MONTHLY_INVESTMENT_TARGET, through)
                    ?: return null
            InvestmentRecapMonth(date, progress.confirmed, progress.pending, target)
        }
    return InvestmentYearRecap(through.year, goal, months, investmentRecapPurchases(snapshot, through))
}
