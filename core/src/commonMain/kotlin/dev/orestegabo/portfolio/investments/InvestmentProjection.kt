package dev.orestegabo.portfolio.investments

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private const val MONTHS_PER_PROJECTION_YEAR = 12
private const val MAX_PROJECTION_MONTHS = 1200
private const val AUCTION_CYCLE_START_YEAR = 2026
private const val AUCTION_CYCLE_START_MONTH = 7
// Retain the existing bid-boundary offset, independently of monetary rounding.
private const val BID_BOUNDARY_OFFSET = .001
private const val MIN_MODELED_COUPON_RATE = .1065
private const val MAX_MODELED_COUPON_RATE = .135
private const val MODELED_WITHHOLDING_RATE = .05

private val defaultProjectionJson =
    """
    {
      "monthlyContribution":300000,
      "contributionPeriods":[{"id":"default","amount":300000,"startMonth":1,"endMonth":240}],
      "horizonYears":20,"startMonth":7,"startYear":2026,"tenorYears":7,
      "allowedTenors":[5,7,10,15,20,25],
      "tenorCouponRates":{"5":0.11,"7":0.115,"10":0.12,"15":0.129,"20":0.131,"25":0.1325},
      "annualCouponRate":0.115,"couponPaymentsPerYear":2,"reinvestmentRate":1,
      "auctionFillRate":0.67,"purchaseMinimum":100000,"purchaseCharge":11000
    }
"""
        .trimIndent()
private val defaultProjectionTenors = listOf(5, 7, 10, 15, 20, 25)
private val auctionTenorCycle = listOf(7, 10, 15, 20, 5, 7, 10, 25, 15, 10, 20, 7)
private val projectionSummaryFields =
    listOf(
        "finalPortfolio" to "closingPortfolio",
        "finalCashBalance" to "closingCashBalance",
        "finalAccountValue" to "totalAccountValue",
        "totalContributions" to "totalContributions",
        "totalCoupons" to "totalCoupons",
        "totalReinvested" to "totalReinvested",
        "annualBondPassiveIncome" to "annualBondPassiveIncome",
        "annualPassiveIncome" to "annualPassiveIncome",
        "monthlyPassiveIncome" to "monthlyPassiveIncome",
    )
private val projectionMilestones =
    listOf(
        "milestone50m" to 50_000_000.0,
        "milestone100m" to 100_000_000.0,
        "milestone200m" to 200_000_000.0,
    )

/** Hypothetical monthly model. Preserve the established simulator arithmetic and cash-flow order. */
object InvestmentProjection {
    fun startingLot(p: JsonRecord, a: JsonRecord): JsonRecord? {
        if (
            InvestmentStatus.fromWireOrNull(p.text("status")) != InvestmentStatus.ACTIVE ||
                p.projectionNumber("faceValue") <= 0 ||
                p.projectionNumber("couponRate") < 0
        ) {
            return null
        }
        val maturity = projectionMonthIndex(a, p.text("maturityDate"))?.takeIf { it >= 1 } ?: return null
        val date = p.text("settlementDate").ifEmpty { p.text("purchaseDate") }
        val purchaseMonth = projectionMonthIndex(a, date) ?: 0
        val schedule = startingCouponSchedule(p.optJSONArray("couponDates") ?: JsonList(), a, maturity)
        val frequency = max(1.0, p.projectionNumber("couponFrequency", 2.0).takeUnless { it == 0.0 } ?: 2.0)
        val face = p.projectionNumber("faceValue")
        val rate = p.projectionNumber("couponRate")
        val netRate = rate * (1 - p.projectionNumber("withholdingTaxRate"))
        return JsonRecord()
            .put("id", "actual-${p.text("id")}")
            .put("purchaseMonth", purchaseMonth)
            .put("purchaseDate", date)
            .put("maturityMonth", maturity)
            .put("maturityDate", p.text("maturityDate"))
            .put("amount", face)
            .put("cashCost", p.projectionNumber("amountInvested"))
            .put("tenorYears", p.projectionNumber("tenorYears"))
            .put("annualCouponRate", rate)
            .put("netAnnualCouponRate", netRate)
            .put("couponFrequency", frequency)
            .put("couponMonths", schedule.map { it.optInt("month") })
            .put("couponSchedule", schedule)
            .put("grossCouponAmount", p.projectionNumber("grossCouponAmount", cents(face * rate / frequency)))
            .put(
                "netCouponAmount",
                p.projectionNumber(
                    "netCouponAmount",
                    cents(face * rate * (1 - p.projectionNumber("withholdingTaxRate")) / frequency),
                ),
            )
    }

    suspend fun project(input: JsonRecord): JsonRecord {
        val assumptions = JsonRecord(defaultProjectionJson)
        input.optJSONObject("assumptions")?.element()?.forEach { (key, value) -> assumptions.put(key, value) }
        val real =
            if (input.optBoolean("includeHoldings")) {
                input.rows("purchases").mapNotNull { startingLot(it, assumptions) }
            } else {
                null
            }
        val rows = calculate(assumptions, input.rows("injections"), real)
        return JsonRecord().put("rows", rows).put("summary", summarize(rows))
    }

    suspend fun calculate(
        a: JsonRecord,
        injections: List<JsonRecord> = emptyList(),
        starting: List<JsonRecord>? = null,
    ): List<JsonRecord> {
        val setup = projectionSetup(a)
        val ledger = ProjectionLedger(setup, starting)
        return (1..setup.months).map { month ->
            currentCoroutineContext().ensureActive()
            ledger.monthRow(month, injections)
        }
    }

    fun summarize(rows: List<JsonRecord>): JsonRecord {
        val last = rows.lastOrNull() ?: JsonRecord()
        val summary = JsonRecord()
        for ((output, field) in projectionSummaryFields) {
            summary.put(output, last.projectionNumber(field))
        }
        // Encounter order is intentional: this API summarizes supplied rows without sorting them.
        for ((key, threshold) in projectionMilestones) {
            summary.put(
                key,
                rows.firstOrNull { it.projectionNumber("totalAccountValue") >= threshold }?.optInt("month"),
            )
        }
        val crossover = rows.firstOrNull {
            it.projectionNumber("annualPassiveIncome") >
                it.projectionNumber("personalContribution") * MONTHS_PER_PROJECTION_YEAR
        }
        return summary.put(
            "passiveIncomeCrossoverYear",
            crossover?.let { ceil(it.projectionNumber("month") / MONTHS_PER_PROJECTION_YEAR).toInt() },
        )
    }
}

private fun JsonRecord.projectionNumber(key: String, fallback: Double = 0.0): Double = optDouble(key, fallback)

/** Month arithmetic only; document/domain admission owns full calendar-date validation. */
private fun projectionMonthIndex(assumptions: JsonRecord, date: String): Int? {
    val parts = date.split('-')
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return null
    if (year == 0 || month == 0) return null
    return (year - assumptions.optInt("startYear")) * MONTHS_PER_PROJECTION_YEAR + month -
        assumptions.optInt("startMonth") + 1
}

private fun startingCouponSchedule(dates: JsonList, assumptions: JsonRecord, maturity: Int): List<JsonRecord> =
    (0 until dates.length()).mapNotNull { index ->
        val day = dates.getString(index)
        projectionMonthIndex(assumptions, day)
            ?.takeIf { it in 1..maturity }
            ?.let { month ->
                JsonRecord().put("date", day).put("month", month)
            }
    }

private data class ProjectionCalendarMonth(val year: Int, val month: Int)

/** Values fixed at calculation start, together with the existing live assumption lookup boundary. */
private data class ProjectionSetup(
    val assumptions: JsonRecord,
    val months: Int,
    val periods: List<JsonRecord>,
    val frequency: Double,
    val interval: Double,
    val fillRate: Double,
    val allowedTenors: List<Int>,
) {
    fun calendar(month: Int): ProjectionCalendarMonth {
        val index =
            assumptions.optInt("startYear") * MONTHS_PER_PROJECTION_YEAR + assumptions.optInt("startMonth") - 1 +
                month - 1
        return ProjectionCalendarMonth(
            floor(index / MONTHS_PER_PROJECTION_YEAR.toDouble()).toInt(),
            (index % MONTHS_PER_PROJECTION_YEAR + MONTHS_PER_PROJECTION_YEAR) % MONTHS_PER_PROJECTION_YEAR + 1,
        )
    }

    fun auctionTenor(calendar: ProjectionCalendarMonth): Int {
        val offset =
            (calendar.year - AUCTION_CYCLE_START_YEAR) * MONTHS_PER_PROJECTION_YEAR +
                (calendar.month - AUCTION_CYCLE_START_MONTH)
        return auctionTenorCycle[(offset % auctionTenorCycle.size + auctionTenorCycle.size) % auctionTenorCycle.size]
    }

    fun modeledLot(month: Int, amount: Double, tenor: Int, cost: Double): JsonRecord {
        val rate = couponRate(tenor).coerceIn(MIN_MODELED_COUPON_RATE, MAX_MODELED_COUPON_RATE)
        val maturity = month + tenor * MONTHS_PER_PROJECTION_YEAR
        return JsonRecord()
            .put("id", "modeled-$month")
            .put("purchaseMonth", month)
            .put("purchaseDate", modeledDate(month))
            .put("maturityMonth", maturity)
            .put("maturityDate", modeledDate(maturity))
            .put("amount", amount)
            .put("cashCost", cost)
            .put("tenorYears", tenor)
            .put("annualCouponRate", rate)
            .put("netAnnualCouponRate", rate * (1 - MODELED_WITHHOLDING_RATE))
            .put("couponFrequency", frequency)
    }

    private fun modeledDate(month: Int): String {
        val calendar = calendar(month)
        return "${calendar.year}-${calendar.month.toString().padStart(2, '0')}-05"
    }

    private fun couponRate(tenor: Int): Double {
        val configured = assumptions.optJSONObject("tenorCouponRates")?.optDouble(tenor.toString()) ?: Double.NaN
        if (configured.isFinite() && configured > 0) return configured
        if (tenor == assumptions.optInt("tenorYears")) return assumptions.projectionNumber("annualCouponRate")
        return JsonRecord(defaultProjectionJson)
            .getJSONObject("tenorCouponRates")
            .optDouble(tenor.toString(), assumptions.projectionNumber("annualCouponRate"))
    }
}

private fun projectionSetup(assumptions: JsonRecord): ProjectionSetup {
    val months =
        max(1, roundUsingHalfOffset(assumptions.projectionNumber("horizonYears") * MONTHS_PER_PROJECTION_YEAR).toInt())
    require(months <= MAX_PROJECTION_MONTHS) { "Use a horizon of at most 100 years." }
    require(assumptions.projectionNumber("purchaseMinimum") > 0) { "Purchase minimum must be positive." }
    val periods =
        assumptions.rows("contributionPeriods").ifEmpty {
            listOf(
                JsonRecord()
                    .put("amount", assumptions.projectionNumber("monthlyContribution"))
                    .put("startMonth", 1)
                    .put("endMonth", months),
            )
        }
    val frequency = max(1.0, assumptions.projectionNumber("couponPaymentsPerYear"))
    val interval = MONTHS_PER_PROJECTION_YEAR / frequency
    val fill = assumptions.projectionNumber("auctionFillRate").coerceIn(0.0, 1.0)
    val tenors =
        assumptions
            .optJSONArray("allowedTenors")
            ?.let { array ->
                (0 until array.length()).mapNotNull { array.getString(it).toDoubleOrNull()?.toInt() }
            }
            .orEmpty()
            .ifEmpty { defaultProjectionTenors }
    return ProjectionSetup(assumptions, months, periods, frequency, interval, fill, tenors)
}

private data class ProjectionAuction(
    val intended: Double,
    val purchase: Double,
    val charge: Double,
    val newLot: JsonRecord?,
)

private fun ProjectionSetup.auction(month: Int, tenor: Int, eligible: Boolean, available: Double): ProjectionAuction {
    val minimum = assumptions.projectionNumber("purchaseMinimum")
    val intended = if (eligible) floor((available + BID_BOUNDARY_OFFSET) / minimum) * minimum else 0.0
    val filled = floor((intended * fillRate + BID_BOUNDARY_OFFSET) / minimum) * minimum
    val purchase = min(intended, filled)
    val charge = if (purchase > 0) max(0.0, assumptions.projectionNumber("purchaseCharge")) else 0.0
    val newLot = if (purchase > 0) modeledLot(month, purchase, tenor, purchase + charge) else null
    return ProjectionAuction(intended, purchase, charge, newLot)
}

/** One calculation's mutable positions and cumulative totals; never a persisted portfolio. */
private class ProjectionLedger(private val setup: ProjectionSetup, starting: List<JsonRecord>?) {
    private val real = starting?.filter {
        it.projectionNumber("amount") > 0 && it.projectionNumber("maturityMonth") >= 1
    }
    private var active = real.orEmpty().filter { it.projectionNumber("purchaseMonth") <= 1 }.toMutableList()
    private var pending = real.orEmpty().filter { it.projectionNumber("purchaseMonth") > 1 }
    private val openingCost = active.sumOf { it.projectionNumber("cashCost", it.projectionNumber("amount")) }
    private var cash = 0.0
    private var contributions = 0.0
    private var coupons = 0.0
    private var reinvested = 0.0

    fun monthRow(month: Int, injections: List<JsonRecord>): JsonRecord {
        val added = pending.filter { it.projectionNumber("purchaseMonth") == month.toDouble() }
        active.addAll(added)
        pending = pending.filter { it.projectionNumber("purchaseMonth") != month.toDouble() }
        val realPurchase =
            if (month == 1) openingCost
            else added.sumOf { it.projectionNumber("cashCost", it.projectionNumber("amount")) }
        val calendar = setup.calendar(month)
        val tenor = setup.auctionTenor(calendar)
        val eligible = tenor in setup.allowedTenors
        val openingPortfolio = active.sumOf { it.projectionNumber("amount") }
        val openingCash = cash
        val personal =
            setup.periods.sumOf {
                if (month >= it.projectionNumber("startMonth") && month <= it.projectionNumber("endMonth")) {
                    max(0.0, it.projectionNumber("amount"))
                } else {
                    0.0
                }
            }
        val monthlyInjections = injections.filter { it.projectionNumber("month") == month.toDouble() }
        val injected = monthlyInjections.sumOf { it.projectionNumber("amount") }
        // Pay due coupons before redeeming principal; both can fund the same month's auction.
        val payments = couponPayments(month, setup.interval)
        val payment = payments.sumOf { it.projectionNumber("couponAmount") }
        val matured =
            active
                .filter { it.projectionNumber("maturityMonth") == month.toDouble() }
                .sumOf { it.projectionNumber("amount") }
        active = active.filter { it.projectionNumber("maturityMonth") != month.toDouble() }.toMutableList()
        val reinvestment = payment * setup.assumptions.projectionNumber("reinvestmentRate")
        val available = cents(openingCash + personal + injected + reinvestment + matured)
        val auction = setup.auction(month, tenor, eligible, available)
        auction.newLot?.let { active.add(it) }
        // Legacy charges are additional contributions/cost, not a second cash deduction here.
        cash = cents(available - auction.purchase)
        val portfolio = active.sumOf { it.projectionNumber("amount") }
        contributions += personal + injected + realPurchase + auction.charge
        coupons += payment
        reinvested += reinvestment
        val annual = active.sumOf { it.projectionNumber("amount") * it.projectionNumber("netAnnualCouponRate") }
        return JsonRecord()
            .put("month", month)
            .put("year", ceil(month / MONTHS_PER_PROJECTION_YEAR.toDouble()).toInt())
            .put("monthInYear", (month - 1) % MONTHS_PER_PROJECTION_YEAR + 1)
            .put("calendarMonth", calendar.month)
            .put("calendarYear", calendar.year)
            .put("openingPortfolio", openingPortfolio)
            .put("openingCashBalance", openingCash)
            .put("personalContribution", personal)
            .put("cashInjection", injected)
            .put("cashInjectionLabels", monthlyInjections.map { it.text("label") })
            .put("realBondPurchase", realPurchase)
            .put("purchaseCharge", auction.charge)
            .put("auctionTenorYears", tenor)
            .put("auctionEligible", eligible)
            .put("couponPayment", payment)
            .put("couponPayments", payments)
            .put("reinvestedCoupon", reinvestment)
            .put("maturedPrincipal", matured)
            .put("availableCash", available)
            .put("intendedBondBid", auction.intended)
            .put("unfilledBondBid", auction.intended - auction.purchase)
            .put("newBondPurchase", auction.purchase)
            .put("newBondPurchaseLot", auction.newLot)
            .put("activeBondCount", active.size)
            .put("closingCashBalance", cash)
            .put("closingPortfolio", portfolio)
            .put("totalAccountValue", portfolio + cash)
            .put("totalContributions", contributions)
            .put("totalCoupons", coupons)
            .put("totalReinvested", reinvested)
            .put("annualBondPassiveIncome", annual)
            .put("annualPassiveIncome", annual)
            .put("monthlyPassiveIncome", annual / MONTHS_PER_PROJECTION_YEAR)
    }

    private fun couponPayments(month: Int, interval: Double): List<JsonRecord> = active.flatMap { lot ->
        val dates: List<String?> =
            if (lot.has("couponSchedule")) {
                // Even an empty explicit schedule suppresses inferred frequency-based dates.
                lot.rows("couponSchedule")
                    .filter {
                        it.projectionNumber("month") == month.toDouble() &&
                            month <= lot.projectionNumber("maturityMonth")
                    }
                    .distinctBy { it.text("date") }
                    .map { it.text("date") }
            } else if (
                interval % 1 == 0.0 &&
                    month > lot.projectionNumber("purchaseMonth") &&
                    month <= lot.projectionNumber("maturityMonth") &&
                    (month - lot.projectionNumber("purchaseMonth")) % interval == 0.0
            ) {
                listOf(null)
            } else {
                emptyList()
            }
        dates.map { date -> lot.couponPayment(date) }
    }
}

private fun JsonRecord.couponPayment(date: String?): JsonRecord =
    JsonRecord()
        .put("lotId", text("id"))
        .put("purchaseDate", text("purchaseDate"))
        .also { if (date != null) it.put("couponDate", date) }
        .put("amountInvested", projectionNumber("amount"))
        .put(
            "grossCouponAmount",
            projectionNumber(
                "grossCouponAmount",
                projectionNumber("amount") *
                    (projectionNumber("annualCouponRate") / projectionNumber("couponFrequency")),
            ),
        )
        .put(
            "couponAmount",
            projectionNumber(
                "netCouponAmount",
                projectionNumber("amount") *
                    (projectionNumber("netAnnualCouponRate") / projectionNumber("couponFrequency")),
            ),
        )
