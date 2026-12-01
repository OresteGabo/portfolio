package dev.orestegabo.portfolio.investments

/** Public auction details only. An application is never proof of a personal allocation. */
internal fun parseBondApplicationDocument(text: String,usedOcr: Boolean): JsonRecord? {
    if(!text.matchesPattern("TREASURY\\s+BOND\\s+APPLICATION\\s+FORM"))return null
    if(text.length>200_000)throw DocumentParseException()
    fun fieldDate(label: String): String {
        val raw=capture(text,"$label\\s*(?:\\([^)]*\\))?\\s*:\\s*(\\d{1,2}/\\d{1,2}/\\d{4})")
        val parts=raw.split('/')
        if(parts.size!=3)throw DocumentParseException()
        return isoDocumentDate(parts[2].toInt(),parts[1].toInt(),parts[0].toInt()) ?: throw DocumentParseException()
    }
    val name=capture(text,"T\\s*-?\\s*Bond\\s*n[°ºo.]*\\s*:\\s*([^\\r\\n]{1,100}?)\\s+DATED\\s+")
    val normalized=name.replace(Regex("\\s"),"").uppercase().replace(Regex("YRS?$"),"YR")
    if(!normalized.matches(Regex("FXD\\d+/\\d{4}/\\d{1,2}YR")))throw DocumentParseException()
    val tenor=capture(text,"Tenor\\s*:\\s*(\\d{1,2})\\s*years?").toIntOrNull() ?: throw DocumentParseException()
    val issuance=fieldDate("(?:Issuance|Reopen) date")
    val settlement=fieldDate("Settlement date")
    val maturity=fieldDate("(?:Redemption|Maturity) date")
    if(tenor !in 1..50 || issuance>settlement || settlement>=maturity)throw DocumentParseException()
    val fields=JsonRecord().put("bondName",normalized).put("tenorYears",tenor).put("issuanceDate",issuance)
        .put("settlementDate",settlement).put("maturityDate",maturity).put("issuer","BNR").put("currency","RWF")
    return JsonRecord().put("kind","bond-application").put("fields",fields).put("usedOcr",usedOcr)
        .put("parser",parserIdentity("BNR","bond-application","treasury-bond-application"))
}
