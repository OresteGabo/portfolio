package dev.orestegabo.portfolio.investments

private const val MAX_STATEMENT_ROWS = 500
private const val MAX_STATEMENT_PURCHASE_AMOUNT = 1e13
private val statementBrokerPattern = pattern("""\bBK\s+CAPITAL\b""")
private val statementHeaderPattern = pattern("""\bCLIENT\s+STATEMENT\b""")
private val statementBalanceCurrencyPattern = pattern("""\bBalance[ \t]*\(([^\n)]*)\)""")
private val statementCurrencyFieldPattern = pattern("""\b(?:Settlement[ \t]+)?Currency[ \t]*:[ \t]*([^\n]*)""")
private val statementCurrencyNoticePattern = pattern("""All\s+figures\s+are\s+in[ \t]+([^\n]*)""")
private val statementSupportedCurrencyPattern = pattern("""RWF[.;]?""")
// Retain the existing foreign-code exclusions, including lower-case text from OCR/extraction.
private val statementForeignCurrencyPattern = pattern("""\b(?:USD|EUR|GBP)\b""")
private val statementDatePattern = pattern("""^(\d{1,2})-(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)-(\d{4})$""")
private val statementFromPattern = pattern("From\\s+Date\\s*:[ \\t]*(\\S+)")
private val statementToPattern = pattern("To\\s+Date\\s*:[ \\t]*(\\S+)")
private val statementOpeningPattern = pattern("""Opening\s+Balance\s+As\s+On""")
private val statementClosingPattern = pattern("""Closing\s+Balance\s+As\s+On""")
private val statementRowStartPattern = pattern("""^\s*(\S+-\S+)\s+([A-Za-z][A-Za-z-]*)\b""", multiline = true)
private val statementWhitespacePattern = Regex("\\s+")
private val statementLineBreakPattern = Regex("\\r?\\n")
private val statementAmountTokenPattern = Regex("""[+\-\d.,()]+""")
private val statementSeparatedSignPattern = Regex("[+-]")
private val statementBondCostPattern = pattern("""\bBond\s+Cost\b""")
private val statementDividendPattern = pattern("""\bdividend\b""")
private val statementCouponPattern = pattern("""\bcoupon\b""")
private val statementFeePattern = pattern("""\b(?:fee|fees|charge|charges|custody|commission|levy)\b""")
private val statementTradePattern =
    pattern("""Purchase\s+of\s+([A-Z][A-Z0-9]{1,9})\s+(\S+)\s*@\s*(\S+)\s+on\s+(\d{2})-(\d{2})-(\d{4})""")
private val statementContractPattern =
    pattern(
        """\bPurchase[ \t]+(\d+#)(?:([0-9]+)\b|[ \t]+(\d+)(?=[ \t]+Purchase\b|[ \t]*(?:\r?\n|$))|[^\n]*\n[ \t]*(\d+)(?=[ \t]+(?:by\b|[A-Za-z][A-Za-z0-9]*[ \t]*-)|[ \t]*(?:\r?\n|$)))""",
    )
private val statementBondTitlePattern = pattern("""\b([A-Za-z]+\s+Bond\s+Cost)\b""")

private data class StatementPeriod(val from: String, val through: String)

/** Columns and source position stay attached to the row before interpreting its narrative. */
private data class StatementRow(
    val block: String,
    val text: String,
    val date: String,
    val type: String,
    val number: Int,
    val debit: Double,
    val credit: Double,
) {
    val isPurchase: Boolean
        get() = type == "purchase" || type == "journal" && statementBondCostPattern.containsMatchIn(text)
}

private data class StatementLedger(val purchases: List<JsonRecord>, val movements: List<JsonRecord>)

internal fun parseStatementDocument(raw: String, usedOcr: Boolean): JsonRecord? {
    familyCheck(raw)
    if (!statementBrokerPattern.containsMatchIn(raw) || !statementHeaderPattern.containsMatchIn(raw)) {
        return null
    }
    if (!raw.hasOnlyRwfStatementCurrencies()) {
        failStatement()
    }
    val period = readStatementPeriod(raw)
    val ledger = readStatementLedger(statementLedgerText(raw), period)
    return JsonRecord()
        .put("kind", InvestmentDocumentKind.STATEMENT.wireValue)
        .put("parser", bkStatement())
        .put("broker", "BK Capital")
        .put("currency", SupportedCurrency.RWF.code)
        .put("fromDate", period.from)
        .put("toDate", period.through)
        .put("rows", ledger.purchases)
        .put("movements", ledger.movements)
        .put("usedOcr", usedOcr)
}

private fun failStatement(): Nothing = throw DocumentParseException()

private fun String.hasOnlyRwfStatementCurrencies(): Boolean {
    val balances = statementBalanceCurrencyPattern.findAll(this).map { it.groupValues[1].trim() }.toList()
    if (balances.isEmpty() || balances.any { !it.equals(SupportedCurrency.RWF.code, ignoreCase = true) }) {
        return false
    }
    val declarations = statementCurrencyFieldPattern.findAll(this) + statementCurrencyNoticePattern.findAll(this)
    // A supported balance heading never authorizes amounts explicitly declared in another currency.
    return !statementForeignCurrencyPattern.containsMatchIn(this) &&
        declarations.all { statementSupportedCurrencyPattern.matches(it.groupValues[1].trim()) }
}

private fun statementDate(text: String): String {
    val match = statementDatePattern.find(text) ?: return ""
    return isoDocumentDate(
            match.groupValues[3].toInt(),
            documentMonths.indexOf(match.groupValues[2].lowercase()) + 1,
            match.groupValues[1].toInt(),
            bounded = false,
        )
        .orEmpty()
}

private fun readStatementPeriod(raw: String): StatementPeriod {
    val fromDate = statementDate(capture(raw, statementFromPattern))
    val toDate = statementDate(capture(raw, statementToPattern))
    if (fromDate.isEmpty() || toDate.isEmpty() || toDate < fromDate) failStatement()
    return StatementPeriod(fromDate, toDate)
}

private fun statementLedgerText(raw: String): String {
    val opening = statementOpeningPattern.findAll(raw).toList()
    val closing = statementClosingPattern.findAll(raw).toList()
    if (opening.size != 1 || closing.size != 1 || closing[0].range.first < opening[0].range.first) {
        failStatement()
    }
    return raw.substring(opening[0].range.last + 1, closing[0].range.first).also { if (it.isEmpty()) failStatement() }
}

private fun readStatementLedger(ledger: String, period: StatementPeriod): StatementLedger {
    val starts = statementRowStartPattern.findAll(ledger).toList()
    val purchases = mutableListOf<JsonRecord>()
    val movements = mutableListOf<JsonRecord>()
    for ((index, match) in starts.withIndex()) {
        val block = ledger.substring(match.range.first, starts.getOrNull(index + 1)?.range?.first ?: ledger.length)
        val row = readStatementRow(block, match, index + 1, period)
        if (row.isPurchase) {
            purchases.add(row.purchaseRecord())
        } else {
            row.movementRecord()?.let(movements::add)
        }
    }
    // Keep this admission after every row: individual ambiguity failures retain their precedence.
    if (purchases.isEmpty() && movements.isEmpty() || purchases.size + movements.size > MAX_STATEMENT_ROWS) {
        failStatement()
    }
    return StatementLedger(purchases, movements)
}

private fun readStatementRow(
    block: String,
    match: MatchResult,
    number: Int,
    period: StatementPeriod,
): StatementRow {
    val text = block.replace(statementWhitespacePattern, " ").trim()
    val date = statementDate(match.groupValues[1])
    if (date.isEmpty() || date < period.from || date > period.through) failStatement()
    val columns =
        block
            .split(statementLineBreakPattern)
            .map { it.trim().split(statementWhitespacePattern) }
            .filter { tokens ->
                tokens.size >= 2 && tokens.takeLast(2).all(statementAmountTokenPattern::matches)
            }
    if (columns.size != 1) failStatement()
    val tokens = columns[0]
    if (statementSeparatedSignPattern.matches(tokens.getOrNull(tokens.size - 3).orEmpty())) failStatement()
    val debit = documentNumber(tokens[tokens.size - 2]) ?: failStatement()
    val credit = documentNumber(tokens.last()) ?: failStatement()
    return StatementRow(block, text, date, match.groupValues[2].lowercase(), number, debit, credit)
}

private fun StatementRow.movementRecord(): JsonRecord? {
    if (debit > 0 && credit > 0) failStatement()
    if (debit == 0.0 && credit == 0.0) return null
    val kind =
        when {
            statementDividendPattern.containsMatchIn(text) -> "dividend"
            statementCouponPattern.containsMatchIn(text) -> "coupon"
            statementFeePattern.containsMatchIn(text) -> "fee"
            type == "receipt" -> "cash-receipt"
            else -> "other"
        }
    val title =
        when (kind) {
            "cash-receipt" -> "Cash receipt"
            "fee" -> "Statement fee"
            "coupon" -> "Coupon movement"
            "dividend" -> "Dividend movement"
            else -> "Other statement movement"
        }
    return JsonRecord()
        .put("kind", kind)
        .put("date", date)
        .put("amount", if (debit != 0.0) debit else credit)
        .put("direction", if (debit != 0.0) "debit" else "credit")
        .put("rowNumber", number)
        .put("title", title)
}

private fun StatementRow.purchaseRecord(): JsonRecord {
    if (debit <= 0 || debit > MAX_STATEMENT_PURCHASE_AMOUNT || credit != 0.0) failStatement()
    if (type == "purchase") return equityPurchaseRecord()
    val title = statementBondTitlePattern.find(text)?.groupValues?.get(1) ?: "Bond purchase"
    return JsonRecord()
        .put("kind", "bond")
        .put("rowNumber", number)
        .put("date", date)
        .put("amount", debit)
        .put("title", title)
}

private fun StatementRow.equityPurchaseRecord(): JsonRecord {
    val trade = statementTradePattern.find(text) ?: failStatement()
    val contract = statementContractPattern.find(block) ?: failStatement()
    val shares = documentNumber(trade.groupValues[2]) ?: failStatement()
    val price = documentNumber(trade.groupValues[3]) ?: failStatement()
    val tradeDate = "${trade.groupValues[6]}-${trade.groupValues[5]}-${trade.groupValues[4]}"
    if (shares % 1 != 0.0 || shares <= 0 || price <= 0 || tradeDate != date || debit < shares * price) {
        failStatement()
    }
    val ticker = trade.groupValues[1].uppercase()
    val contractNote = contract.groupValues[1] + (2..4).firstNotNullOf { index -> contract.groups[index]?.value }
    return JsonRecord()
        .put("kind", "equity")
        .put("rowNumber", number)
        .put("date", date)
        .put("amount", debit)
        .put("title", ticker)
        .put("ticker", ticker)
        .put("shares", shares)
        .put("pricePerShare", price)
        .put("contractNote", contractNote)
}
