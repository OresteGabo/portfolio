package dev.orestegabo.portfolio.investments

private const val MAX_APPLICATION_TEXT_LENGTH = 200_000
private const val MIN_APPLICATION_TENOR = 1
private const val MAX_APPLICATION_TENOR = 50
private const val APPLICATION_QUOTE_DECIMALS = 6
private const val MAX_ACCRUED_INTEREST_PER_100 = 100.0
private const val MAX_APPLICATION_CLEAN_PRICE = 1000.0

private val applicationHeaderPattern = pattern("TREASURY\\s+BOND\\s+APPLICATION\\s+FORM")
private val applicationNamePattern = pattern("T\\s*-?\\s*Bond\\s*n[°ºo.]*\\s*:\\s*([^\\r\\n]{1,100}?)\\s+DATED\\s+")
private val applicationNameWhitespace = Regex("\\s")
private val applicationYearSuffixPattern = Regex("YRS?$")
private val applicationNameFormat = Regex("FXD\\d+/\\d{4}/\\d{1,2}YR")
private val applicationTenorPattern = pattern("Tenor\\s*:\\s*(\\d{1,2})\\s*years?")
private val applicationIssuanceDatePattern = applicationDatePattern("(?:Issuance|Reopen) date")
private val applicationSettlementDatePattern = applicationDatePattern("Settlement date")
private val applicationMaturityDatePattern = applicationDatePattern("(?:Redemption|Maturity) date")
private val applicationAccruedInterestPattern =
    pattern(
        "(?:\\bAI\\b|Accrued\\s+Interest(?:\\s*\\(AI\\))?)\\s*(?:=|:)\\s*(?:FRW|RWF)\\s*([^\\s()]+)\\s+per\\s+(?:FRW|RWF)\\s*100(?![\\w.,])",
    )
private val applicationCleanPricePattern =
    pattern(
        "Clean\\s+price(?:\\s*\\(\\s*(?:%|per\\s+(?:FRW|RWF)\\s*100)\\s*\\))?\\s*(?:=|:)\\s*(?:(?:FRW|RWF)\\s*)?([^\\s()]+)",
    )

/** Public terms do not include an investor allocation or an assumed coupon/clean price. */
private data class ApplicationTerms(
    val bondName: String,
    val tenorYears: Int,
    val issuanceDate: String,
    val settlementDate: String,
    val maturityDate: String,
) {
    fun toRecord(): JsonRecord =
        JsonRecord()
            .put("bondName", bondName)
            .put("tenorYears", tenorYears)
            .put("issuanceDate", issuanceDate)
            .put("settlementDate", settlementDate)
            .put("maturityDate", maturityDate)
            .put("issuer", "BNR")
            .put("currency", SupportedCurrency.RWF.code)
}

/** Public auction details only. An application is never proof of a personal allocation. */
internal fun parseBondApplicationDocument(text: String, usedOcr: Boolean): JsonRecord? {
    if (!applicationHeaderPattern.containsMatchIn(text)) return null
    if (text.length > MAX_APPLICATION_TEXT_LENGTH) throw DocumentParseException()
    val fields = readApplicationTerms(text).toRecord()
    optionalApplicationQuote(text, applicationAccruedInterestPattern, MAX_ACCRUED_INTEREST_PER_100)?.let {
        fields.put("accruedInterestPer100", it)
    }
    optionalApplicationQuote(text, applicationCleanPricePattern, MAX_APPLICATION_CLEAN_PRICE, positive = true)?.let {
        fields.put("cleanPricePercent", it)
    }
    return JsonRecord()
        .put("kind", InvestmentDocumentKind.BOND_APPLICATION.wireValue)
        .put("fields", fields)
        .put("usedOcr", usedOcr)
        .put(
            "parser",
            parserIdentity("BNR", InvestmentDocumentKind.BOND_APPLICATION.wireValue, "treasury-bond-application"),
        )
}

private fun readApplicationTerms(text: String): ApplicationTerms {
    val name =
        capture(text, applicationNamePattern)
            .replace(applicationNameWhitespace, "")
            .uppercase()
            .replace(applicationYearSuffixPattern, "YR")
    if (!applicationNameFormat.matches(name)) throw DocumentParseException()
    val tenor = capture(text, applicationTenorPattern).toIntOrNull() ?: throw DocumentParseException()
    // Keep source capture order: conflicting date labels must fail before chronology admission.
    val issuance = applicationDate(text, applicationIssuanceDatePattern)
    val settlement = applicationDate(text, applicationSettlementDatePattern)
    val maturity = applicationDate(text, applicationMaturityDatePattern)
    if (tenor !in MIN_APPLICATION_TENOR..MAX_APPLICATION_TENOR || issuance > settlement || settlement >= maturity) {
        throw DocumentParseException()
    }
    return ApplicationTerms(name, tenor, issuance, settlement, maturity)
}

private fun applicationDatePattern(label: String): Regex =
    pattern("$label\\s*(?:\\([^)]*\\))?\\s*:\\s*(\\d{1,2}/\\d{1,2}/\\d{4})")

private fun applicationDate(text: String, expression: Regex): String {
    val parts = capture(text, expression).split('/')
    if (parts.size != 3) throw DocumentParseException()
    return isoDocumentDate(parts[2].toInt(), parts[1].toInt(), parts[0].toInt()) ?: throw DocumentParseException()
}

/** Missing or malformed optional quotes remain unknown; conflicting readable quotes are rejected. */
private fun optionalApplicationQuote(
    text: String,
    expression: Regex,
    maximum: Double,
    positive: Boolean = false,
): Double? {
    val tokens =
        expression
            .findAll(text)
            .map { it.groupValues[1].let { token -> if (positive) token.removeSuffix("%") else token } }
            .toList()
    if (tokens.isEmpty()) return null
    val values = tokens.map { documentNumber(it, decimals = APPLICATION_QUOTE_DECIMALS) }
    if (values.any { it == null || it !in 0.0..maximum || positive && it <= 0 }) return null
    val unique = values.filterNotNull().distinct()
    if (unique.size != 1) throw DocumentParseException()
    return unique.single()
}
