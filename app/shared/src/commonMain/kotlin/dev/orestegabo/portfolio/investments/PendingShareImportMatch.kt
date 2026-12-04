package dev.orestegabo.portfolio.investments

/**
 * Suggestions only: execution can happen later and at a different price. The user must choose an order; the contract's
 * actual date and costs remain authoritative. Exact price/month suggestions lead, without choosing one automatically.
 */
internal fun matchingPendingShareOrders(review: JsonRecord, orders: List<JsonRecord>): List<JsonRecord> {
    if (review.documentKind != InvestmentDocumentKind.EQUITY) return emptyList()
    val purchase = runCatching { importedPurchaseInput(review) }.getOrNull() ?: return emptyList()
    if (listOf("shares", "pricePerShare").any { !purchase.optDouble(it).isFinite() || purchase.optDouble(it) <= 0 })
        return emptyList()
    val tradeDate = calendarDate(purchase.text("tradeDate")) ?: return emptyList()
    return orders
        .filter { order ->
            order.text("id").isNotBlank() &&
                pendingShareIdentityMatches(purchase, order) &&
                pendingShareExecutionDateMatches(purchase, order)
        }
        .sortedByDescending { order ->
            val requestDate = requireNotNull(calendarDate(order.text("requestDate")))
            val priceConfidence = if (order.optDouble("pricePerShare") == purchase.optDouble("pricePerShare")) 2 else 0
            val monthConfidence =
                if (requestDate.year == tradeDate.year && requestDate.month == tradeDate.month) 1 else 0
            priceConfidence + monthConfidence
        }
}

/**
 * Only a full matching security/quantity may complete an order; actual contract costs are authoritative. Explicit
 * linking may intentionally select a purchase older than the recorded request. Chronology only narrows automatic
 * suggestions.
 */
internal fun pendingShareContractInput(review: JsonRecord, order: JsonRecord): JsonRecord {
    require(review.documentKind == InvestmentDocumentKind.EQUITY) {
        "Choose the share purchase contract for this order."
    }
    val body = importedPurchaseInput(review)
    require(pendingShareIdentityMatches(body, order)) {
        "This contract does not match the pending security or number of shares. Edit the order first if the quantity changed."
    }
    return body
}

private fun pendingShareIdentityMatches(purchase: JsonRecord, order: JsonRecord): Boolean {
    val ticker = purchase.text("ticker").trim()
    val currency = purchase.text("currency")
    val expectedIsin = order.text("isin").trim()
    return ShareOrderStatus.fromWireOrNull(order.text("status")) == ShareOrderStatus.PENDING &&
        ticker.isNotBlank() &&
        ticker.equals(order.text("ticker").trim(), true) &&
        currency.isNotBlank() &&
        currency == order.text("currency") &&
        purchase.optDouble("shares").let { it.isFinite() && it > 0 && it == order.optDouble("shares") } &&
        (expectedIsin.isBlank() || expectedIsin.equals(purchase.text("isin").trim(), true))
}

private fun pendingShareExecutionDateMatches(purchase: JsonRecord, order: JsonRecord): Boolean {
    val requested = calendarDate(order.text("requestDate")) ?: return false
    val traded = calendarDate(purchase.text("tradeDate")) ?: return false
    return traded >= requested
}
