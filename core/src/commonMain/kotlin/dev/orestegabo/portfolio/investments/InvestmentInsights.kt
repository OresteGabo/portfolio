package dev.orestegabo.portfolio.investments

import kotlin.math.abs
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private const val MAX_OUTLOOK_MONTHS = 120
// Existing decimal-money reconciliation allowance, not a new floating-point epsilon.
private const val PURCHASE_FEE_RECONCILIATION_TOLERANCE = .02
private val insightCurrencyPattern = Regex("[A-Z]{3}")
private val outlookStatuses = setOf(InvestmentStatus.ACTIVE, InvestmentStatus.SUBMITTED)
private val feeHistoryBondStatuses =
    setOf(InvestmentStatus.ACTIVE, InvestmentStatus.MATURED, InvestmentStatus.SOLD, InvestmentStatus.SUBMITTED)
private val feeHistoryShareStatuses = setOf(InvestmentStatus.ACTIVE, InvestmentStatus.SOLD)

/** Read-only views over persisted purchases. These are neither cash receipts nor investment recommendations. */
enum class InsightIssueReason {
    INVALID_RECORD,
    INCOMPLETE_COUPON_TERMS,
    UNAVAILABLE_SCHEDULE,
    INCOMPLETE_COSTS,
}

data class InsightIssue(val purchaseId: String, val name: String, val reason: InsightIssueReason)

data class BondCashFlow(
    val purchaseId: String,
    val name: String,
    val currency: String,
    val date: LocalDate,
    val kind: BondCashFlowKind,
    val amount: Double,
    val grossCoupon: Double = 0.0,
    val estimatedDate: Boolean = false,
)

data class BondCashFlowMonth(
    val month: LocalDate,
    val currency: String,
    val grossCoupons: Double,
    val netCoupons: Double,
    val principal: Double,
    val flows: List<BondCashFlow>,
) {
    val withholding
        get() = moneyTotal(listOf(grossCoupons, -netCoupons))
}

data class BondCashFlowOutlook(
    val from: LocalDate,
    val untilExclusive: LocalDate,
    val months: List<BondCashFlowMonth>,
    val issues: List<InsightIssue>,
)

/**
 * Twelve calendar buckets include the remaining part of the current month; today is included. Principal is redemption
 * at recorded face value, not income. No reinvestment or future purchases.
 */
fun PortfolioSnapshot.bondCashFlowOutlook(asOf: LocalDate, monthCount: Int = 12): BondCashFlowOutlook {
    require(monthCount in 1..MAX_OUTLOOK_MONTHS)
    val first = LocalDate(asOf.year, asOf.month, 1)
    val end = first.plus(DatePeriod(months = monthCount))
    val contributions =
        purchases
            .filter { InvestmentStatus.fromWireOrNull(it.text("status")) in outlookStatuses }
            .map { it.outlookContribution(asOf, end) }
    val flows =
        contributions
            .flatMap { it.flows }
            .sortedWith(compareBy({ it.date }, { it.currency }, { it.purchaseId }, { it.kind.ordinal }))
    val currencies = contributions.mapNotNull { it.currency }.toSet()
    return BondCashFlowOutlook(
        asOf,
        end,
        cashFlowMonths(first, monthCount, currencies, flows),
        contributions.mapNotNull { it.issue },
    )
}

/** A record may retain a known principal flow even when its coupon terms produce an issue. */
private data class PurchaseOutlook(
    val currency: String? = null,
    val flows: List<BondCashFlow> = emptyList(),
    val issue: InsightIssue? = null,
)

private fun JsonRecord.outlookContribution(asOf: LocalDate, end: LocalDate): PurchaseOutlook {
    val bought = calendarDate(text("purchaseDate"))
    val maturity = calendarDate(text("maturityDate"))
    val face = validAmount("faceValue")
    val currency = text("currency")
    if (
        bought == null ||
            maturity == null ||
            face == null ||
            face <= 0 ||
            maturity <= bought ||
            !currency.validCurrency()
    ) {
        return PurchaseOutlook(issue = insightIssue(InsightIssueReason.INVALID_RECORD))
    }
    if (
        InvestmentStatus.fromWireOrNull(text("status")) != InvestmentStatus.SUBMITTED && bought > asOf ||
            maturity < asOf
    )
        return PurchaseOutlook()
    val flows = mutableListOf<BondCashFlow>()
    if (maturity < end) {
        flows +=
            BondCashFlow(
                text("id"),
                text("bondName"),
                currency,
                maturity,
                BondCashFlowKind.PRINCIPAL,
                roundedMoney(face),
            )
    }
    // Record principal before checking coupons; missing coupon data must not erase known redemption.
    val terms = terms()
    if (
        terms == null ||
            validAmount("couponRate") == null ||
            validAmount("withholdingTaxRate") == null ||
            !has("couponFrequency")
    ) {
        return PurchaseOutlook(currency, flows, insightIssue(InsightIssueReason.INCOMPLETE_COUPON_TERMS))
    }
    val dates = couponSchedule(terms)
    if (dates.isEmpty() && terms.couponRate > 0) {
        return PurchaseOutlook(currency, flows, insightIssue(InsightIssueReason.UNAVAILABLE_SCHEDULE))
    }
    val estimated = text("scheduleConfidence") != "confirmed" || terms.confirmedDates.isEmpty()
    if (terms.couponRate > 0) {
        for (date in dates.filter { it >= asOf && it < end }) {
            flows +=
                BondCashFlow(
                    text("id"),
                    text("bondName"),
                    currency,
                    date,
                    BondCashFlowKind.COUPON,
                    terms.netCouponPayment(),
                    terms.grossCouponPayment(),
                    estimated,
                )
        }
    }
    return PurchaseOutlook(currency, flows)
}

private fun cashFlowMonths(
    first: LocalDate,
    monthCount: Int,
    currencies: Set<String>,
    flows: List<BondCashFlow>,
): List<BondCashFlowMonth> =
    (0 until monthCount).flatMap { index ->
        val month = first.plus(DatePeriod(months = index))
        currencies.sorted().map { currency ->
            val rows = flows.filter {
                it.currency == currency && it.date.year == month.year && it.date.month == month.month
            }
            BondCashFlowMonth(
                month,
                currency,
                moneyTotal(rows.map { it.grossCoupon }),
                moneyTotal(rows.filter { it.kind == BondCashFlowKind.COUPON }.map { it.amount }),
                moneyTotal(rows.filter { it.kind == BondCashFlowKind.PRINCIPAL }.map { it.amount }),
                rows,
            )
        }
    }

enum class PurchaseFeeKind {
    BOND,
    EQUITY,
}

data class PurchaseFeeLine(
    val purchaseId: String,
    val name: String,
    val currency: String,
    val date: LocalDate,
    val kind: PurchaseFeeKind,
    val consideration: Double,
    val accruedInterest: Double,
    val fees: Double,
    val cashCost: Double,
)

data class CurrencyPurchaseFees(val currency: String, val purchases: List<PurchaseFeeLine>) {
    val consideration = moneyTotal(purchases.map { it.consideration })
    val accruedInterest = moneyTotal(purchases.map { it.accruedInterest })
    val bondFees = moneyTotal(purchases.filter { it.kind == PurchaseFeeKind.BOND }.map { it.fees })
    val equityFees = moneyTotal(purchases.filter { it.kind == PurchaseFeeKind.EQUITY }.map { it.fees })
    val fees = moneyTotal(purchases.map { it.fees })
    val cashCost = moneyTotal(purchases.map { it.cashCost })
    /** Recorded charges / trade consideration, excluding accrued interest and the fees themselves. */
    val feeRate = consideration.takeIf { it > 0 }?.let { fees / it }
}

data class PurchaseFeeAnalysis(val currencies: List<CurrencyPurchaseFees>, val issues: List<InsightIssue>)

/**
 * Acquisition history, not current holdings valuation. Sold/matured acquisitions remain historical costs; Pending
 * requests use recorded estimates. Cancelled/future completed purchases and aggregate rows are excluded.
 */
fun PortfolioSnapshot.purchaseFeeAnalysis(asOf: LocalDate): PurchaseFeeAnalysis {
    require(recentPurchaseIds == null && recentHoldingIds == null) {
        "Fee analysis requires complete purchase history."
    }
    val bonds =
        purchases
            .filter { InvestmentStatus.fromWireOrNull(it.text("status")) in feeHistoryBondStatuses }
            .map { it.bondPurchaseFee(asOf) }
    val shares =
        (holdings.filter { InvestmentStatus.fromWireOrNull(it.text("status")) in feeHistoryShareStatuses } +
                pendingShares())
            .map {
                it.equityPurchaseFee(asOf)
            }
    // Preserve bond-before-share issue ordering and the existing per-currency date/ID ordering.
    val reads = bonds + shares
    val rows = reads.mapNotNull { it.line }
    val currencies =
        rows
            .groupBy { it.currency }
            .entries
            .sortedBy { it.key }
            .map { (currency, entries) ->
                CurrencyPurchaseFees(
                    currency,
                    entries.sortedWith(compareByDescending<PurchaseFeeLine> { it.date }.thenBy { it.purchaseId }),
                )
            }
    return PurchaseFeeAnalysis(currencies, reads.mapNotNull { it.issue })
}

/** Both fields are absent only when a future completed purchase is outside the reporting scope. */
private data class PurchaseFeeRead(val line: PurchaseFeeLine? = null, val issue: InsightIssue? = null)

private fun JsonRecord.bondPurchaseFee(asOf: LocalDate): PurchaseFeeRead {
    val date = calendarDate(text("purchaseDate"))
    if (date != null && date > asOf && InvestmentStatus.fromWireOrNull(text("status")) != InvestmentStatus.SUBMITTED)
        return PurchaseFeeRead()
    val face = validAmount("faceValue")
    val price = validAmount("pricePercent")
    val accrued = validAmount("accruedInterestPaid")
    val fees = validAmount("feesPaid")
    if (
        date == null ||
            !text("currency").validCurrency() ||
            face == null ||
            face <= 0 ||
            price == null ||
            price <= 0 ||
            accrued == null ||
            fees == null
    ) {
        return PurchaseFeeRead(issue = insightIssue(InsightIssueReason.INCOMPLETE_COSTS))
    }
    val estimate = validBondSettlementEstimate()
    val consideration = estimate?.getDouble("cleanConsideration") ?: decimalAmount(listOf(face, price), 100)
    return PurchaseFeeRead(
        line =
            PurchaseFeeLine(
                text("id"),
                text("bondName"),
                text("currency"),
                date,
                PurchaseFeeKind.BOND,
                consideration,
                estimate?.getDouble("accruedInterest") ?: accrued,
                estimate?.getDouble("fees") ?: fees,
                estimate?.getDouble("cashCost") ?: bondCashCost(),
            ),
    )
}

private fun JsonRecord.equityPurchaseFee(asOf: LocalDate): PurchaseFeeRead {
    val date = calendarDate(text("tradeDate"))
    if (date != null && date > asOf) return PurchaseFeeRead()
    val gross = validAmount("grossConsideration")
    val fees = validAmount("totalCharges")
    val payable = validAmount("netAmountPayable")
    if (
        date == null ||
            !text("currency").validCurrency() ||
            text("id").startsWith("aggregate:") ||
            gross == null ||
            gross <= 0 ||
            fees == null ||
            payable == null ||
            abs(moneyTotal(listOf(gross, fees, -payable))) > PURCHASE_FEE_RECONCILIATION_TOLERANCE
    ) {
        return PurchaseFeeRead(issue = insightIssue(InsightIssueReason.INCOMPLETE_COSTS, equityFeeName()))
    }
    return PurchaseFeeRead(
        line =
            PurchaseFeeLine(
                text("id"),
                equityFeeName(),
                text("currency"),
                date,
                PurchaseFeeKind.EQUITY,
                roundedMoney(gross),
                0.0,
                roundedMoney(fees),
                roundedMoney(payable),
            ),
    )
}

private fun JsonRecord.insightIssue(reason: InsightIssueReason, name: String = text("bondName")): InsightIssue =
    InsightIssue(text("id"), name, reason)

private fun JsonRecord.equityFeeName(): String = text("securityName").ifBlank { text("ticker") }

private fun String.validCurrency(): Boolean = insightCurrencyPattern.matches(this)

private fun JsonRecord.validAmount(key: String): Double? =
    optDouble(key).takeIf { has(key) && !isNull(key) && it.isFinite() && it >= 0 }

private fun moneyTotal(values: List<Double>): Double = decimalAmount(emptyList(), addends = values)
