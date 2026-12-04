package dev.orestegabo.portfolio.investments

import kotlinx.datetime.LocalDate

private const val MAX_LEDGER_NOTE_LENGTH = 500
private const val MAX_LEDGER_AMOUNT = 1e15
private const val MAX_SALE_PRICE = 1e12
private val ledgerCurrencyPattern = Regex("[A-Z]{3}")

/** Original purchases stay immutable; balances are derived from a small ledger of actual events. */
fun shareBalances(holdings: List<JsonRecord>, entries: List<JsonRecord>): List<JsonRecord> {
    if (holdings.isEmpty()) return emptyList()
    // Per-call index only: keep encounter order and ignore unrelated holding IDs, without caching
    // derived financial state or rounding allocated costs before the existing monetary boundary.
    val holdingIds = holdings.mapTo(mutableSetOf()) { it.text("id") }
    val salesByHolding =
        entries
            .asSequence()
            .filter {
                CashLedgerKind.fromWireOrNull(it.text("kind")) == CashLedgerKind.SALE &&
                    it.text("holdingId") in holdingIds
            }
            .groupBy { it.text("holdingId") }
    return holdings.map { lot ->
        val sales = salesByHolding[lot.text("id")].orEmpty()
        val sold = sales.sumOf { it.optDouble("shares", 0.0) }
        val original = lot.optDouble("shares", 0.0)
        val remaining = (original - sold).coerceAtLeast(0.0)
        JsonRecord(lot.toString())
            .put("remainingShares", remaining)
            .put("soldShares", sold)
            .put(
                "remainingCost",
                if (original > 0) remainingShareCost(lot.optDouble("netAmountPayable", 0.0), sales) else 0.0,
            )
    }
}

fun validateLedgerEntry(
    raw: JsonRecord,
    holdings: List<JsonRecord>,
    prior: List<JsonRecord>,
    today: LocalDate,
): JsonRecord {
    val kind = requireNotNull(CashLedgerKind.fromWireOrNull(raw.text("kind"))) { "Choose a transaction type." }
    val date = requireNotNull(calendarDate(raw.text("date"))) { "Enter a valid transaction date." }
    require(date <= today) { "Transactions cannot be dated in the future." }
    val currency = raw.text("currency")
    require(ledgerCurrencyPattern.matches(currency)) { "Choose a three-letter currency." }
    val result = JsonRecord().put("kind", kind.wireValue).put("date", date.toString()).put("currency", currency)
    val note = raw.text("note").trim()
    require(note.length <= MAX_LEDGER_NOTE_LENGTH) { "Keep the note under 500 characters." }
    result.put("note", note)

    // Keep common admission before purchase/sale checks: callers display the first failure.
    if (kind.requiresSharePurchase) {
        val lot = ledgerHolding(raw.text("holdingId"), holdings, currency, date)
        result.put("holdingId", lot.text("id")).put("ticker", lot.text("ticker"))
        if (kind == CashLedgerKind.SALE) {
            return result.appendShareSale(raw, lot, prior)
        }
    }
    val amount = raw.getDouble("amount")
    require(amount > 0 && amount <= MAX_LEDGER_AMOUNT) { "Enter a positive amount." }
    return result.put("amount", amount)
}

private fun ledgerHolding(
    holdingId: String,
    holdings: List<JsonRecord>,
    currency: String,
    date: LocalDate,
): JsonRecord {
    val lot = holdings.singleOrNull { it.text("id") == holdingId } ?: error("Choose a saved share purchase.")
    require(lot.text("currency") == currency && date.toString() >= lot.text("tradeDate")) {
        "Use the purchase currency and a date on or after purchase."
    }
    return lot
}

private data class ShareSaleTerms(
    val quantity: Double,
    val price: Double,
    val fees: Double,
    val tax: Double,
)

private fun validatedSaleTerms(raw: JsonRecord, available: Double): ShareSaleTerms {
    val quantity = raw.getDouble("shares")
    val price = raw.getDouble("price")
    val fees = raw.optDouble("fees", 0.0)
    val tax = raw.optDouble("tax", 0.0)
    require(
        quantity > 0 &&
            quantity % 1.0 == 0.0 &&
            quantity <= available &&
            price > 0 &&
            price <= MAX_SALE_PRICE &&
            fees.isFinite() &&
            fees >= 0 &&
            tax.isFinite() &&
            tax >= 0,
    ) {
        "Check the quantity, price and charges. You cannot sell more shares than remain."
    }
    return ShareSaleTerms(quantity, price, fees, tax)
}

private fun JsonRecord.appendShareSale(
    raw: JsonRecord,
    lot: JsonRecord,
    prior: List<JsonRecord>,
): JsonRecord {
    require(InvestmentStatus.fromWireOrNull(lot.text("status")) == InvestmentStatus.ACTIVE) {
        "Only an active share purchase can be sold."
    }
    val holdingId = lot.text("id")
    val priorSales = prior.filter {
        CashLedgerKind.fromWireOrNull(it.text("kind")) == CashLedgerKind.SALE && it.text("holdingId") == holdingId
    }
    val available = lot.optDouble("shares") - priorSales.sumOf { it.optDouble("shares", 0.0) }
    val terms = validatedSaleTerms(raw, available)
    val gross = decimalAmount(listOf(terms.quantity, terms.price))
    require(gross <= MAX_LEDGER_AMOUNT && saleChargesWithinProceeds(terms.fees, terms.tax, gross)) {
        "Sale charges cannot exceed proceeds."
    }
    // Unlike the balance read model's zero fallback, a missing sale cost must still fail admission.
    val remainingCost = remainingShareCost(lot.optDouble("netAmountPayable"), priorSales)
    // The final sale consumes the remaining cost, including earlier partial-sale rounding.
    val allocated =
        if (terms.quantity == available) {
            remainingCost
        } else {
            proportionalCost(lot.optDouble("netAmountPayable"), terms.quantity, lot.optDouble("shares"))
                .coerceAtMost(remainingCost)
        }
    val net = decimalAmount(emptyList(), addends = listOf(gross, -terms.fees, -terms.tax))
    return put("shares", terms.quantity)
        .put("price", terms.price)
        .put("fees", terms.fees)
        .put("tax", terms.tax)
        .put("amount", net)
        .put("allocatedCost", allocated)
        .put("realizedGain", decimalAmount(emptyList(), addends = listOf(net, -allocated)))
}

private fun remainingShareCost(originalCost: Double, sales: List<JsonRecord>): Double =
    decimalAmount(
        emptyList(),
        addends = listOf(originalCost) + sales.map { -it.optDouble("allocatedCost", 0.0) },
    )

data class RecordedCash(val currency: String, val balance: Double, val dividends: Double, val realizedGain: Double)

fun recordedCash(
    portfolio: PortfolioSnapshot,
    receipts: List<JsonRecord>,
    entries: List<JsonRecord>,
    today: LocalDate,
): List<RecordedCash> {
    val through = today.toString()
    val sources =
        RecordedCashSources(
            events = entries.filter { it.text("date") <= through },
            bonds =
                portfolio.purchases.filter {
                    InvestmentStatus.fromWireOrNull(it.text("status")) != InvestmentStatus.SUBMITTED &&
                        it.text("purchaseDate") <= through
                },
            shares = portfolio.holdings.filter { it.text("tradeDate") <= through },
            // A scheduled or automatic coupon is not a manually confirmed cash receipt.
            confirmedCoupons =
                receipts.filter {
                    it.optBoolean("received") && it.text("method") == "manual" && it.text("dueDate") <= through
                },
        )
    return sources.currencies().map { currency -> sources.summary(currency) }
}

private data class RecordedCashSources(
    val events: List<JsonRecord>,
    val bonds: List<JsonRecord>,
    val shares: List<JsonRecord>,
    val confirmedCoupons: List<JsonRecord>,
) {
    fun currencies(): List<String> =
        (events.map { it.text("currency") } + (bonds + shares + confirmedCoupons).map { it.text("currency") })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

    fun summary(currency: String): RecordedCash {
        val currencyEvents = events.filter { it.text("currency") == currency }
        val incoming = currencyEvents.map {
            it.optDouble("amount", 0.0) *
                if (CashLedgerKind.fromWireOrNull(it.text("kind")) == CashLedgerKind.WITHDRAWAL) -1 else 1
        }
        val spent =
            bonds.filter { it.text("currency") == currency }.map { -it.bondCashCost() } +
                shares.filter { it.text("currency") == currency }.map { -it.optDouble("netAmountPayable", 0.0) }
        val coupons = confirmedCoupons.filter { it.text("currency") == currency }.map { it.optDouble("amount", 0.0) }
        return RecordedCash(
            currency = currency,
            balance = decimalAmount(emptyList(), addends = incoming + spent + coupons),
            dividends =
                decimalAmount(
                    emptyList(),
                    addends =
                        currencyEvents
                            .filter { CashLedgerKind.fromWireOrNull(it.text("kind")) == CashLedgerKind.DIVIDEND }
                            .map { it.optDouble("amount", 0.0) },
                ),
            realizedGain =
                decimalAmount(
                    emptyList(),
                    addends =
                        currencyEvents
                            .filter { CashLedgerKind.fromWireOrNull(it.text("kind")) == CashLedgerKind.SALE }
                            .map { it.optDouble("realizedGain", 0.0) },
                ),
        )
    }
}
