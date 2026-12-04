package dev.orestegabo.portfolio.investments

import kotlin.math.abs
import kotlin.math.max

private const val MAX_BOND_TENOR_YEARS = 100
private const val MAX_BOND_PRICE_PERCENT = 1000
private const val MAX_COUPON_PERCENT = 100
private const val MIN_RECOGNITION_TERM_COUNT = 2
private const val SEMIANNUAL_COUPON_FREQUENCY = 2
private const val INVESTOR_AMOUNT_COUNT = 4
private const val ISSUANCE_TOTAL_COUNT = 3
private const val SETTLEMENT_RECONCILIATION_ALLOWANCE = 1

private val documentDatePattern =
    pattern(
        """([\dIlioO]{1,2})\s*[-/.]?\s*(Jan|Feb|Mar|Apr|May|Jun|Ju[lI]|Aug|Sep|Oct|Nov|Dec)[a-z]*\s*[-/.]?\s*([\dIlioO]{2,4})(?!\d)""",
    )
private val numericBondDatePattern = Regex("""^(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})(?=\s|$)""")
private val ocrOnePattern = Regex("[Ili]")
private val ocrZeroPattern = Regex("[oO]")
private val ocrJulyPattern = Regex("^jui$")
private val bondWhitespacePattern = Regex("\\s")
private val bondTokenSeparator = Regex("\\s+")
private val bondArtifactPattern = Regex("[|_]")
private val bondRecognitionPattern = pattern("""INVESTOR\s+RESULTS|RESULTS\s+OF[\s\S]{0,80}TREASURY\s+BOND""")
private val bondNamePattern =
    pattern("""(?:ISSUANCE\s+NUMBER|ISSUE\s+NUMBER)\s*[:\s]*([A-Z]+\d+\s*/\s*\d{4}\s*/\s*\d+\s*(?:YR|Y))""")
private val bondIsinPattern =
    pattern("""(?:BOND\s+CODE|ISIN(?:\s*/\s*SECURITY\s+CODE)?)\s*[:\s]*([A-Z]{2}[A-Z0-9/.-]{8,30})""")
private val governmentIssuerPattern = pattern("NATIONAL BANK OF RWANDA|GOVERNMENT OF RWANDA|BANKI NKURU")
private val bondTenorPattern = pattern("""TENOR\s*[:\s]*(\S+?)\s*Y(?:ears)?(?=\s|$)""")
private val bondResultsTenorPattern = pattern("""RESULTS\s+OF\s+(\d+)\s+YEAR""")
private val bondPricePattern = pattern("""(?:^|\n)\s*(?:EXECUTED\s+)?PRICE\s*[:\s]*(\S+)""")
private val bondCouponRatePattern = pattern("""C[ao]upon\s+(?:Interest\s+)?rate\s*[:\s]*([^\s%]+)\s*%(?=\s|$)""")
private val bondSettlementPattern = pattern("""SETTLEMENT\s+DATE[ \t:]*(?:\n[ \t]*)*([\dIlioO][^\n]*)""")
private val bondRedemptionPattern = pattern("""REDEMP?E?TION\s+DATE[ \t:]*(?:\n[ \t]*)*([\dIlioO][^\n]*)""")
private val bondMaturityPattern = pattern("""MATURITY\s+DATE[ \t:]*(?:\n[ \t]*)*([\dIlioO][^\n]*)""")
private val bondInvestorSectionPattern = pattern("""INVESTOR\s+RESULTS""")
private val bondSignedSectionPattern = pattern("""Digitally\s+signed""")
private val bondAllocationPattern = pattern("Allocation")
private val bondCouponAmountPattern = pattern("""Coupon\s+Am[o0]unt""")
private val investorNumberStartPattern = Regex("""^[+-]?\d""")
private val investorSeparatedSignPattern = pattern("""[+-]\s+\d""")
private val bondBrokerPattern = pattern("""BK\s+CAPITAL""")
// Keep this legacy schedule terminator distinct from the broader redemption-field grammar.
private val bondSchedulePattern =
    pattern(
        """COUPON\s+PAYMENT(?:\s+DATES)?([\s\S]*?)(?=SETTLEMENT\s+DATE|REDEMP?TION\s+DATE|MATURITY\s+DATE|INVESTOR\s+RESULTS|$)""",
    )
private val issuanceSummaryPattern = pattern("""SUMMARY\s+MARKET\s+RESULTS""")
private val issuanceRepairFieldPattern =
    pattern(
        """((?:ISSUANCE|ISSUE)\s+NUMBER|BOND\s+CODE|SETTLEMENT\s+DATE|REDEMP?E?TION\s+DATE|MATURITY\s+DATE|Coupon\s+(?:Interest\s+)?rate|Y\s*ield\s+rate)([^\n]+)""",
    )
private val issuanceSplitYearPattern =
    pattern("""((?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\s*-\s*)(\d)\s+(\d)\b""")
private val issuanceDatePattern = pattern("""\b(\d(?:\s*\d)?)\s*[-/]\s*(\d(?:\s*\d)?)\s*[-/]\s*(\d(?:\s*\d){3})\b""")
private val issuanceTotalPattern =
    Regex("""(?<![\d,.\-])\b\d(?:\s*\d){0,2}(?:\s*,\s*\d\s*\d\s*\d){2,}(?:\s*\.\s*\d+)?\b(?![\d,.])""")
private val issuanceSignedTotalPattern = pattern("""[+-]\s+\d[\d\s]*,""")
private val issuanceBidCountPattern = Regex("""^\s+(\d+)\s+[\d\s.]+%""")
private val issuanceYieldPattern = pattern("""Y\s*ield\s+rate\s*[:\s]*([^\s%]+)\s*%(?=\s|$)""")

private val requiredInvestorFields =
    linkedMapOf(
        "bondName" to "Bond name",
        "isin" to "Security code",
        "tenorYears" to "Tenor",
        "faceValue" to "Your allocated principal",
        "pricePercent" to "Executed price",
        "couponRate" to "Coupon rate",
        "settlementDate" to "Settlement date",
        "maturityDate" to "Maturity date",
        "firstCouponDate" to "Coupon schedule",
    )
private val requiredIssuanceFields =
    listOf(
        "bondName",
        "isin",
        "tenorYears",
        "pricePercent",
        "couponRate",
        "settlementDate",
        "maturityDate",
        "firstCouponDate",
        "issuanceDate",
        "amountOffered",
        "appliedAmount",
        "amountSold",
        "bidCount",
        "yieldRate",
    )
private val issuancePersonalFields = setOf("purchaseDate", "faceValue", "broker")
private val issuanceTotalFields = listOf("amountOffered", "appliedAmount", "amountSold")

private fun digits(value: String): String = value.replace(ocrOnePattern, "1").replace(ocrZeroPattern, "0")

private fun bondDate(value: String): String? {
    val text = value.trim()
    numericBondDatePattern.find(text)?.let { match ->
        return isoDocumentDate(
            match.groupValues[3].toInt(),
            match.groupValues[2].toInt(),
            match.groupValues[1].toInt(),
        )
    }
    val match = documentDatePattern.find(text)?.takeIf { it.range.first == 0 } ?: return null
    val year = digits(match.groupValues[3]).toInt()
    val month = match.groupValues[2].lowercase().take(3).replace(ocrJulyPattern, "jul")
    return isoDocumentDate(
        if (year < 100) 2000 + year else year,
        documentMonths.indexOf(month) + 1,
        digits(match.groupValues[1]).toInt(),
    )
}

private fun bondNumber(value: String): Double? {
    if (value.isEmpty()) return null
    val token = value.replace(bondWhitespacePattern, "")
    return documentNumber(token, max(2, token.substringAfter('.', "").length))
}

internal fun recognizedBond(result: JsonRecord, text: String): Boolean {
    val fields = result.getJSONObject("fields")
    val terms =
        listOf("tenorYears", "couponRate", "settlementDate", "maturityDate").count {
            fields.has(it) && fields.text(it).isNotEmpty()
        }
    return (fields.text("bondName").isNotEmpty() || fields.text("isin").isNotEmpty()) &&
        terms >= MIN_RECOGNITION_TERM_COUNT &&
        (fields.text("issuer") == "Government of Rwanda" || bondRecognitionPattern.containsMatchIn(text))
}

internal fun parseBondDocument(raw: String, usedOcr: Boolean): JsonRecord {
    familyCheck(raw)
    val text = raw.replace("\r", "").replace(bondArtifactPattern, " ")
    val fields = JsonRecord()
    val warnings = mutableListOf<String>()
    readBondIdentity(text, fields)
    readBondFinancialTerms(text, fields)
    readBondTermDates(text, fields, warnings)
    readInvestorAllocation(text, fields, warnings)
    readBondCouponSchedule(text, fields, warnings, usedOcr)
    if (usedOcr) {
        warnings.add(
            "This PDF needed text recognition. Check every value, especially the security code, principal, and coupon dates, against the original.",
        )
    }
    return JsonRecord()
        .put("parser", bnrInvestor())
        .put("fields", fields)
        .put("warnings", warnings)
        .put(
            "missingFields",
            requiredInvestorFields.filterKeys { !fields.has(it) || fields.text(it).isEmpty() }.values.toList(),
        )
        .put("usedOcr", usedOcr)
}

private fun readBondIdentity(text: String, fields: JsonRecord) {
    capture(text, bondNamePattern)
        .takeIf { it.isNotEmpty() }
        ?.let {
            fields.put("bondName", it.replace(bondWhitespacePattern, "").uppercase())
        }
    capture(text, bondIsinPattern).takeIf { it.isNotEmpty() }?.let { fields.put("isin", it.uppercase()) }
    if (governmentIssuerPattern.containsMatchIn(text)) {
        fields
            .put("issuer", "Government of Rwanda")
            .put("instrumentType", "treasury")
            .put("currency", SupportedCurrency.RWF.code)
            .put("market", "primary")
    }
}

private fun readBondFinancialTerms(text: String, fields: JsonRecord) {
    val tenor = bondNumber(capture(text, bondTenorPattern).ifEmpty { capture(text, bondResultsTenorPattern) })
    if (tenor != null && tenor > 0 && tenor % 1 == 0.0 && tenor <= MAX_BOND_TENOR_YEARS) {
        fields.put("tenorYears", tenor)
    }
    val price = bondNumber(capture(text, bondPricePattern))
    if (price != null && price > 0 && price <= MAX_BOND_PRICE_PERCENT) fields.put("pricePercent", price)
    bondNumber(capture(text, bondCouponRatePattern))
        ?.takeIf { it <= MAX_COUPON_PERCENT }
        ?.let { fields.put("couponRate", it / 100) }
}

private fun readBondTermDates(text: String, fields: JsonRecord, warnings: MutableList<String>) {
    val settlement = capture(text, bondSettlementPattern)
    val maturity = capture(text, bondRedemptionPattern).ifEmpty { capture(text, bondMaturityPattern) }
    bondDate(settlement)?.let {
        fields.put("settlementDate", it).put("purchaseDate", it)
        warnings.add("Trade date defaults to settlement date. Change it if your transaction used a different date.")
    }
    bondDate(maturity)?.let { fields.put("maturityDate", it) }
}

private data class InvestorAllocation(val principal: Double, val settlementAmount: Double)

private fun investorAllocation(section: String): InvestorAllocation? {
    val amounts =
        section.split(bondTokenSeparator).filter(investorNumberStartPattern::containsMatchIn).map { documentNumber(it) }
    if (
        investorSeparatedSignPattern.containsMatchIn(section) ||
            amounts.size != INVESTOR_AMOUNT_COUNT ||
            amounts.any { it == null }
    ) {
        return null
    }
    val principal = amounts[1] ?: return null
    val settlement = amounts[2] ?: return null
    return if (principal > 0) InvestorAllocation(principal, settlement) else null
}

private fun readInvestorAllocation(text: String, fields: JsonRecord, warnings: MutableList<String>) {
    val section = bondInvestorSectionPattern.split(text).getOrNull(1)?.let { bondSignedSectionPattern.split(it)[0] }
    if (
        section != null &&
            bondAllocationPattern.containsMatchIn(section) &&
            bondCouponAmountPattern.containsMatchIn(section)
    ) {
        val allocation = investorAllocation(section)
        if (allocation != null) {
            fields.put("faceValue", allocation.principal)
            if (
                fields.has("pricePercent") &&
                    abs(
                        roundUsingHalfOffset(allocation.principal * fields.optDouble("pricePercent")) / 100 -
                            allocation.settlementAmount,
                    ) > SETTLEMENT_RECONCILIATION_ALLOWANCE
            ) {
                warnings.add(
                    "Settlement amount differs from principal × price. Enter any accrued interest and fees before saving.",
                )
            }
        } else {
            warnings.add(
                "Could not identify one investor allocation unambiguously. Enter your own face value; the total issuance amount was ignored.",
            )
        }
    }
    if (section != null && bondBrokerPattern.containsMatchIn(section)) fields.put("broker", "BK Capital")
}

private fun readBondCouponSchedule(
    text: String,
    fields: JsonRecord,
    warnings: MutableList<String>,
    usedOcr: Boolean,
) {
    val schedule = bondSchedulePattern.find(text)?.groupValues?.get(1)
    var invalidDates = 0
    if (schedule != null) {
        val dates =
            documentDatePattern
                .findAll(schedule)
                .mapNotNull { match ->
                    bondDate(match.value).also { date -> if (date == null) invalidDates++ }
                }
                .toList()
        val unique = dates.distinct().sorted()
        if (unique.size != dates.size) invalidDates++
        if (unique.isNotEmpty()) {
            val filtered = unique.filter {
                (!fields.has("settlementDate") || it > fields.text("settlementDate")) &&
                    (!fields.has("maturityDate") || it <= fields.text("maturityDate"))
            }
            invalidDates += unique.size - filtered.size
            appendBondCouponDates(fields, filtered, warnings, usedOcr, invalidDates)
        }
    }
    if (invalidDates != 0) {
        warnings.add(
            "Some coupon dates were invalid, duplicated, or outside the bond term. Check the schedule against your PDF.",
        )
    }
}

private fun appendBondCouponDates(
    fields: JsonRecord,
    dates: List<String>,
    warnings: MutableList<String>,
    usedOcr: Boolean,
    invalidDates: Int,
) {
    val expectedCount = fields.optInt("tenorYears") * SEMIANNUAL_COUPON_FREQUENCY
    val confirmed = !usedOcr && invalidDates == 0 && fields.has("tenorYears") && dates.size == expectedCount
    fields
        .put("couponDates", dates)
        .put("firstCouponDate", dates.firstOrNull().orEmpty())
        .put("couponFrequency", SEMIANNUAL_COUPON_FREQUENCY)
        .put("scheduleConfidence", if (confirmed) "confirmed" else "estimated")
    if (fields.has("tenorYears") && dates.size != expectedCount) {
        warnings.add(
            "Found ${dates.size} coupon dates; a full ${fields.optInt("tenorYears")}-year semiannual schedule usually has $expectedCount. Check for missing dates or a reopened bond.",
        )
    }
}

internal fun parseIssuanceDocument(raw: String, usedOcr: Boolean): JsonRecord? {
    familyCheck(raw)
    if (!issuanceSummaryPattern.containsMatchIn(raw) || bondInvestorSectionPattern.containsMatchIn(raw)) return null
    val text = repairIssuanceText(raw)
    val base = parseBondDocument(text, usedOcr)
    if (!recognizedBond(base, text)) return null
    val fields =
        JsonRecord().also { result ->
            base
                .getJSONObject("fields")
                .element()
                .filterKeys { it !in issuancePersonalFields }
                .forEach { (key, value) -> result.put(key, value) }
        }
    val summary = issuanceSummaryPattern.split(text).getOrElse(1) { "" }
    appendIssuanceDate(fields, summary)
    appendIssuanceTotals(fields, summary)
    bondNumber(capture(text, issuanceYieldPattern))
        ?.takeIf { it <= MAX_COUPON_PERCENT }
        ?.let { fields.put("yieldRate", it / 100) }
    val warnings =
        base.getJSONArray("warnings").let { values ->
            (0 until values.length()).map(values::getString).filterNot { it.startsWith("Trade date defaults") }
        }
    return JsonRecord()
        .put("kind", InvestmentDocumentKind.BOND_ISSUANCE.wireValue)
        .put("parser", bnrIssuance())
        .put("fields", fields)
        .put("usedOcr", usedOcr)
        .put("warnings", warnings)
        .put("missingFields", requiredIssuanceFields.filter { !fields.has(it) || fields.text(it).isEmpty() })
}

/** Issuance tables can split a single source token into glyphs; repair only existing supported labels. */
private fun repairIssuanceText(raw: String): String {
    val repaired =
        issuanceRepairFieldPattern.replace(raw) {
            it.groupValues[1] + " " + it.groupValues[2].replace(bondWhitespacePattern, "")
        }
    return issuanceSplitYearPattern.replace(repaired) {
        it.groupValues[1] + it.groupValues[2] + it.groupValues[3]
    }
}

private fun appendIssuanceDate(fields: JsonRecord, summary: String) {
    issuanceDatePattern.find(summary)?.let { match ->
        isoDocumentDate(
                bondNumber(match.groupValues[3])!!.toInt(),
                bondNumber(match.groupValues[2])!!.toInt(),
                bondNumber(match.groupValues[1])!!.toInt(),
            )
            ?.let { fields.put("issuanceDate", it) }
    }
}

private fun appendIssuanceTotals(fields: JsonRecord, summary: String) {
    val amountMatches = issuanceTotalPattern.findAll(summary).toList()
    val totals = amountMatches.map { documentNumber(it.value.replace(bondWhitespacePattern, "")) }
    if (
        !issuanceSignedTotalPattern.containsMatchIn(summary) &&
            totals.size == ISSUANCE_TOTAL_COUNT &&
            totals.all { it != null }
    ) {
        issuanceTotalFields.forEachIndexed { index, key -> fields.put(key, totals[index]) }
    }
    amountMatches.lastOrNull()?.let { last ->
        issuanceBidCountPattern.find(summary.substring(last.range.last + 1))?.let {
            fields.put("bidCount", it.groupValues[1].toDouble())
        }
    }
}
