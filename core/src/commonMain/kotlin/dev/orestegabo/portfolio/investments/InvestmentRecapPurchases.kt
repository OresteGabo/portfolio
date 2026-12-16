package dev.orestegabo.portfolio.investments

import kotlinx.datetime.LocalDate

/** Counts recorded purchases in Rwanda. Pending applications and orders are still requests. */
data class InvestmentRecapPurchases(
    val treasuryBondPurchases: Int,
    val pendingTreasuryBondApplications: Int,
    val shareCompanies: List<InvestmentRecapShareCompany>,
    val pendingShareOrders: Int,
) {
    val hasTreasuryActivity: Boolean
        get() = treasuryBondPurchases > 0 || pendingTreasuryBondApplications > 0

    val hasShareActivity: Boolean
        get() = shareCompanies.isNotEmpty() || pendingShareOrders > 0

    val hasActivity: Boolean
        get() = hasTreasuryActivity || hasShareActivity
}

data class InvestmentRecapShareCompany(
    val ticker: String,
    val companyName: String,
    val purchaseCount: Int,
    /** Original whole shares bought, when every admitted lot has a quantity. */
    val sharesPurchased: Double?,
)

/** Admission here follows the goal's calendar, currency and lifecycle rules, then checks the recorded instrument. */
internal fun investmentRecapPurchases(snapshot: PortfolioSnapshot, through: LocalDate): InvestmentRecapPurchases {
    val treasuryStatuses =
        snapshot.purchases
            .filter { it.isTreasuryBond() && it.recapPurchaseDate("purchaseDate", through) != null }
            .map { InvestmentStatus.fromWireOrNull(it.text("status")) }
    val confirmedShareLots =
        snapshot.holdings.mapNotNull { holding ->
            if (
                InvestmentStatus.fromWireOrNull(holding.text("status")) !in confirmedShareContributionStatuses ||
                    !holding.isRseRecord()
            )
                return@mapNotNull null
            val date = holding.recapPurchaseDate("tradeDate", through) ?: return@mapNotNull null
            RecapShareLot(
                holding.rseEquity()?.ticker ?: holding.text("ticker").trim().uppercase(),
                holding.text("securityName").trim(),
                date,
                holding.optDouble("shares").takeIf { it.isFinite() && it > 0.0 && it % 1.0 == 0.0 },
            )
        }
    val pendingShareOrders =
        snapshot.shareOrders.count {
            ShareOrderStatus.fromWireOrNull(it.text("status")) == ShareOrderStatus.PENDING &&
                it.recapPurchaseDate("requestDate", through) != null &&
                it.isRseRecord()
        }
    return InvestmentRecapPurchases(
        treasuryBondPurchases = treasuryStatuses.count { it in confirmedBondContributionStatuses },
        pendingTreasuryBondApplications = treasuryStatuses.count { it == InvestmentStatus.SUBMITTED },
        shareCompanies = recapShareCompanies(confirmedShareLots),
        pendingShareOrders = pendingShareOrders,
    )
}

private data class RecapShareLot(
    val ticker: String,
    val companyName: String,
    val date: LocalDate,
    val shares: Double?,
)

private fun recapShareCompanies(lots: List<RecapShareLot>): List<InvestmentRecapShareCompany> =
    lots
        .groupBy { it.ticker to if (it.ticker.isBlank()) it.companyName.lowercase() else "" }
        .map { (key, companyLots) ->
            val companyName =
                companyLots.filter { it.companyName.isNotBlank() }.maxByOrNull { it.date }?.companyName.orEmpty()
            val quantities = companyLots.mapNotNull { it.shares }
            val shares =
                if (quantities.size == companyLots.size)
                    decimalAmount(emptyList(), addends = quantities).takeIf(Double::isFinite)
                else null
            InvestmentRecapShareCompany(key.first, companyName, companyLots.size, shares)
        }
        .sortedWith(
            compareBy<InvestmentRecapShareCompany> { it.ticker.ifBlank { it.companyName }.lowercase() }
                .thenBy { it.ticker },
        )

private fun JsonRecord.recapPurchaseDate(field: String, through: LocalDate): LocalDate? =
    calendarDate(text(field))?.takeIf {
        it.year == through.year &&
            it <= through &&
            SupportedCurrency.fromCodeOrNull(text("currency")) == SupportedCurrency.RWF
    }

private fun JsonRecord.isTreasuryBond(): Boolean {
    val issuer = text("issuer").trim()
    val government = issuer.equals("Government of Rwanda", ignoreCase = true)
    return when (text("instrumentType").trim().lowercase()) {
        "treasury" -> government || issuer.isBlank()
        "" -> government
        else -> false
    }
}

private fun JsonRecord.isRseRecord(): Boolean =
    when (text("exchange").trim().lowercase()) {
        "rse",
        "rwanda stock exchange" -> true
        "" -> rseEquity() != null
        else -> false
    }

private fun JsonRecord.rseEquity(): RseEquity? =
    RseEquity.fromTickerOrNull(text("ticker").trim().uppercase())
        ?: RseEquity.fromIsinOrNull(text("isin").trim().uppercase())
