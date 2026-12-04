package dev.orestegabo.portfolio.investments

import kotlinx.datetime.*

/** The server records behind every private list and summary. No separate cached totals. */
data class PortfolioSnapshot(
    val purchases: List<JsonRecord> = emptyList(),
    val holdings: List<JsonRecord> = emptyList(),
    val documents: List<JsonRecord> = emptyList(),
    val recentPurchaseIds: Set<String>? = null,
    val recentHoldingIds: Set<String>? = null,
    val monthlyInvestmentTotals: List<JsonRecord>? = null,
    val shareOrders: List<JsonRecord> = emptyList(),
    val couponReferences: List<JsonRecord> = emptyList(),
) {
    fun recentBonds(today: LocalDate) = recentRows(purchases, "purchaseDate", today, recentPurchaseIds)

    fun recentShares(today: LocalDate) = recentRows(holdings, "tradeDate", today, recentHoldingIds)

    /** Select recent companies before limiting, then include every lot in their balances. */
    fun recentShareCompanies(today: LocalDate): List<JsonRecord> {
        val start = today.minus(DatePeriod(years = 1))
        val recent = holdings.filter { row ->
            val date = calendarDate(row.text("tradeDate"))
            date != null &&
                date >= start &&
                date <= today &&
                (recentHoldingIds == null || row.text("id") in recentHoldingIds)
        }
        val companies =
            recent
                .filter { InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.ACTIVE }
                .map { it.text("ticker") to it.text("currency") }
                .toSet()
        val otherIds =
            recent
                .filter { InvestmentStatus.fromWireOrNull(it.text("status")) != InvestmentStatus.ACTIVE }
                .map { it.text("id") }
                .toSet()
        return shareCompanyRows(
                holdings.filter {
                    (InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.ACTIVE &&
                        onOrBefore(it.text("tradeDate"), today) &&
                        (it.text("ticker") to it.text("currency")) in companies) || it.text("id") in otherIds
                },
            )
            .take(12)
    }

    fun activeShares(today: LocalDate) =
        holdings
            .filter {
                InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.ACTIVE &&
                    onOrBefore(it.text("tradeDate"), today)
            }
            .map { lot ->
                JsonRecord(lot.toString())
                    .put("shares", lot.optDouble("remainingShares", lot.optDouble("shares", 0.0)))
                    .put("netAmountPayable", lot.optDouble("remainingCost", lot.optDouble("netAmountPayable", 0.0)))
            }
            .filter { it.optDouble("shares", 0.0) > 0 }

    /** Pending orders contribute to projections without becoming sellable holdings. */
    fun pendingShares() =
        shareOrders
            .filter { ShareOrderStatus.fromWireOrNull(it.text("status")) == ShareOrderStatus.PENDING }
            .map { order ->
                JsonRecord(order.toString())
                    .put("tradeDate", order.text("requestDate"))
                    .put("netAmountPayable", order.optDouble("estimatedTotal", 0.0))
                    .put("totalCharges", order.optDouble("estimatedCommission", 0.0))
            }

    fun investmentShares(today: LocalDate) = activeShares(today) + pendingShares()

    fun investmentBonds(today: LocalDate) = purchases.filter {
        InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.SUBMITTED ||
            InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.ACTIVE &&
                onOrBefore(it.text("purchaseDate"), today)
    }

    fun sharePositions(today: LocalDate): List<SharePosition> =
        investmentShares(today)
            .groupBy { it.text("ticker") to it.text("currency") }
            .map { (key, lots) ->
                SharePosition(
                    key.first,
                    key.second,
                    lots.sumOf { it.optDouble("shares", 0.0) },
                    decimalAmount(emptyList(), addends = lots.map { it.optDouble("netAmountPayable", 0.0) }),
                )
            }

    fun summary(today: LocalDate): List<CurrencyInvestment> {
        val bonds = investmentBonds(today)
        val shares = investmentShares(today)
        return (bonds + shares)
            .map { it.text("currency") }
            .distinct()
            .sorted()
            .map { currency ->
                val currencyBonds = bonds.filter { it.text("currency") == currency }
                val currencyShares = shares.filter { it.text("currency") == currency }
                val couponBonds = currencyBonds.filter {
                    calendarDate(it.text("maturityDate"))?.let { maturity -> maturity > today } == true
                }
                val confirmedCoupon =
                    decimalAmount(
                        emptyList(),
                        addends =
                            couponBonds
                                .filter {
                                    InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.ACTIVE
                                }
                                .map { it.netAnnualBondCoupon() },
                    )
                val pendingCoupons =
                    couponBonds
                        .filter { InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.SUBMITTED }
                        .map { pendingCouponEstimate(it, couponReferences, today) }
                val pendingCoupon = decimalAmount(emptyList(), addends = pendingCoupons.mapNotNull { it.netAnnual })
                CurrencyInvestment(
                    currency,
                    decimalAmount(emptyList(), addends = currencyBonds.map { it.optDouble("faceValue", 0.0) }),
                    decimalAmount(emptyList(), addends = currencyBonds.map { it.bondCashCost() }),
                    decimalAmount(emptyList(), addends = currencyShares.map { it.optDouble("netAmountPayable", 0.0) }),
                    currencyBonds.size,
                    currencyShares.sumOf { it.optInt("lotCount", 1) },
                    decimalAmount(emptyList(), addends = listOf(confirmedCoupon, pendingCoupon)),
                    confirmedCoupon,
                    pendingCoupon,
                    pendingCoupons.count { it.assumed },
                    pendingCoupons.count { it.netAnnual == null },
                )
            }
    }
}

data class SharePosition(val ticker: String, val currency: String, val shares: Double, val cashCost: Double)

data class CurrencyInvestment(
    val currency: String,
    val bondFaceValue: Double,
    val bondCashCost: Double,
    val shareCashCost: Double,
    val bondCount: Int,
    val shareCount: Int,
    val netAnnualCoupon: Double = 0.0,
    val confirmedAnnualCoupon: Double = 0.0,
    val pendingAnnualCoupon: Double = 0.0,
    val estimatedPendingCouponCount: Int = 0,
    val unavailablePendingCouponCount: Int = 0,
) {
    val investedCash
        get() = decimalAmount(emptyList(), addends = listOf(bondCashCost, shareCashCost))
}

private fun onOrBefore(value: String, today: LocalDate) = runCatching {
    LocalDate.parse(value) <= today
}
    .getOrDefault(false)

fun JsonRecord.bondCashCost() =
    validBondSettlementEstimate()?.optDouble("cashCost")
        ?: decimalAmount(
            listOf(optDouble("faceValue", 0.0), optDouble("pricePercent", 100.0)),
            100,
            addends = listOf(optDouble("accruedInterestPaid", 0.0), optDouble("feesPaid", 0.0)),
        )

fun JsonRecord.netAnnualBondCoupon() =
    decimalAmount(
        listOf(optDouble("faceValue", 0.0), optDouble("couponRate", 0.0)),
        taxRate = optDouble("withholdingTaxRate", 0.0),
    )

private fun recentRows(rows: List<JsonRecord>, dateKey: String, today: LocalDate, ids: Set<String>?): List<JsonRecord> {
    val start = today.minus(DatePeriod(years = 1))
    return rows
        .filter { row ->
            val date = calendarDate(row.text(dateKey))
            date != null && date >= start && date <= today && (ids == null || row.text("id") in ids)
        }
        .sortedWith(
            compareByDescending<JsonRecord> { it.text(dateKey) }
                .thenByDescending { it.text("createdAt") }
                .thenBy { it.text("id") },
        )
        .take(12)
}
