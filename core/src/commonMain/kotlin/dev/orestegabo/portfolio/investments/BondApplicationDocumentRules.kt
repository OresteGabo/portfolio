package dev.orestegabo.portfolio.investments

/** Public auction details only. An application is never proof of a personal allocation. */
internal fun parseBondApplicationDocument(text: String, usedOcr: Boolean): JsonRecord? {
    if (!text.matchesPattern("TREASURY\\s+BOND\\s+APPLICATION\\s+FORM")) return null
    if (text.length > 200_000) throw DocumentParseException()
    fun fieldDate(label: String): String {
        val raw = capture(text, "$label\\s*(?:\\([^)]*\\))?\\s*:\\s*(\\d{1,2}/\\d{1,2}/\\d{4})")
        val parts = raw.split('/')
        if (parts.size != 3) throw DocumentParseException()
        return isoDocumentDate(parts[2].toInt(), parts[1].toInt(), parts[0].toInt()) ?: throw DocumentParseException()
    }
    val name = capture(text, "T\\s*-?\\s*Bond\\s*n[°ºo.]*\\s*:\\s*([^\\r\\n]{1,100}?)\\s+DATED\\s+")
    val normalized = name.replace(Regex("\\s"), "").uppercase().replace(Regex("YRS?$"), "YR")
    if (!normalized.matches(Regex("FXD\\d+/\\d{4}/\\d{1,2}YR"))) throw DocumentParseException()
    val tenor = capture(text, "Tenor\\s*:\\s*(\\d{1,2})\\s*years?").toIntOrNull() ?: throw DocumentParseException()
    val issuance = fieldDate("(?:Issuance|Reopen) date")
    val settlement = fieldDate("Settlement date")
    val maturity = fieldDate("(?:Redemption|Maturity) date")
    if (tenor !in 1..50 || issuance > settlement || settlement >= maturity) throw DocumentParseException()
    val fields =
        JsonRecord()
            .put("bondName", normalized)
            .put("tenorYears", tenor)
            .put("issuanceDate", issuance)
            .put("settlementDate", settlement)
            .put("maturityDate", maturity)
            .put("issuer", "BNR")
            .put("currency", "RWF")
    optionalApplicationQuote(
            text,
            "(?:\\bAI\\b|Accrued\\s+Interest(?:\\s*\\(AI\\))?)\\s*(?:=|:)\\s*(?:FRW|RWF)\\s*([^\\s()]+)\\s+per\\s+(?:FRW|RWF)\\s*100(?![\\w.,])",
            100.0,
        )
        ?.let { fields.put("accruedInterestPer100", it) }
    optionalApplicationQuote(
            text,
            "Clean\\s+price(?:\\s*\\(\\s*(?:%|per\\s+(?:FRW|RWF)\\s*100)\\s*\\))?\\s*(?:=|:)\\s*(?:(?:FRW|RWF)\\s*)?([^\\s()]+)",
            1000.0,
            positive = true,
        )
        ?.let { fields.put("cleanPricePercent", it) }
    return JsonRecord()
        .put("kind", "bond-application")
        .put("fields", fields)
        .put("usedOcr", usedOcr)
        .put("parser", parserIdentity("BNR", "bond-application", "treasury-bond-application"))
}

/** Missing or malformed optional quotes remain unknown; conflicting readable quotes are rejected. */
private fun optionalApplicationQuote(
    text: String,
    expression: String,
    maximum: Double,
    positive: Boolean = false,
): Double? {
    val tokens =
        pattern(expression)
            .findAll(text)
            .map { it.groupValues[1].let { token -> if (positive) token.removeSuffix("%") else token } }
            .toList()
    if (tokens.isEmpty()) return null
    val values = tokens.map { documentNumber(it, decimals = 6) }
    if (values.any { it == null || it !in 0.0..maximum || positive && it <= 0 }) return null
    val unique = values.filterNotNull().distinct()
    if (unique.size != 1) throw DocumentParseException()
    return unique.single()
}
