package dev.orestegabo.portfolio.investments

import kotlin.math.abs
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

private const val MAX_SECURITY_NAME_LENGTH = 160
private const val MIN_ISIN_LENGTH = 8
private const val MAX_ISIN_LENGTH = 32
private const val MAX_TICKER_LENGTH = 10
private const val MAX_REFERENCE_LENGTH = 120

// Keep the existing document-number bound for both quantities and financial amounts.
private const val MAX_EQUITY_NUMBER = 1e13

// Preserve the RWF 0.02 allowance when reconciling totals rounded by cents().
// Keep the original Double comparison without introducing an extra epsilon.
private const val TOTAL_RECONCILIATION_TOLERANCE_RWF = .02

// Unread values retain an integer JSON zero; missingFields still prevents saving them.
private const val UNPARSED_NUMBER_DEFAULT = 0

// A single import must contain exactly one purchase contract.
private const val EXPECTED_PURCHASE_CONTRACT_COUNT = 1

private const val DATE_DAY_GROUP_INDEX = 1
private const val DATE_MONTH_GROUP_INDEX = 2
private const val DATE_YEAR_GROUP_INDEX = 3
private const val MONTH_ABBREVIATION_LENGTH = 3

// The leading letter counts toward the ticker length limit. These validators stay case-sensitive.
private val tickerPattern = Regex("[A-Z][A-Z0-9]{1,${MAX_TICKER_LENGTH - 1}}")
private val isinPattern = Regex("[A-Z0-9]{$MIN_ISIN_LENGTH,$MAX_ISIN_LENGTH}")

// RSE equity-market ISIN table:
// https://rse.rw/IMG/pdf/rwanda_stock_exchange_market_report_for_friday_19th_july_2024_.pdf
// Resolve exact identifiers rather than guessing a company from its printed name or truncating ISINs.
private val rseTickersByIsin =
    mapOf(
        "RW000A1JCYA5" to "BOK",
        // Existing broker imports/fixtures also use this shortened BK identifier; retain it without rewriting evidence.
        "RW000A1JCYA" to "BOK",
        "RW000A2DN989" to "IMR",
        "RW000A1H63N6" to "BLR",
        "KE0000000315" to "KCB",
        "KE0000000380" to "NMG",
        "KE0000000489" to "USL",
        "KE0000000554" to "EQTY",
        "ZAE000244737" to "RHB",
        "RW000A3CNNB4" to "MTNR",
        "RW000A2QAPH5" to "CMR",
    )

// pattern() keeps the existing case-insensitive matching of document labels and month names.
private val equityDatePattern =
    pattern(
        """^(\d{1,2})[-/\s](Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)[-/\s](\d{4})(?=\s|$)""",
    )
private val brokerHeaderPattern = pattern("""\bBK\s+CAPITAL\b""")
private val purchaseContractHeaderPattern = pattern("""EQUITY\s+PURCHASE\s+CONTRACT\s+NOTE\s*:""")
private val saleContractHeaderPattern = pattern("""EQUITY\s+SALE\s+CONTRACT""")
// Text extraction may put neighboring PDF columns on one line. Only a known label ends a value;
// arbitrary words after a number or ISIN must remain visible to its validator.
private val adjacentEquityFieldLabels =
    listOf(
            """Security\s+Name""",
            """Trade\s+Date""",
            """Settlement\s+Date""",
            """ISIN\s+Code""",
            """No\.?\s+of\s+Shares""",
            """Exchange""",
            """Price""",
            """CDS\s+Account\s+No\.""",
            """CDS\s+Ref\.\s+No\.""",
            """Trade\s+Report\s+ID""",
            """(?:Settlement\s+)?Currency""",
        )
        .joinToString("|")

private val equityFieldEnd = """(?=[ \t]+(?:$adjacentEquityFieldLabels)[ \t]*:|\n|$)"""

private fun equityScalarFieldPattern(label: String): Regex = pattern("""$label\s*:([^\n]*?)$equityFieldEnd""")

private val contractNotePattern = equityScalarFieldPattern("""EQUITY\s+PURCHASE\s+CONTRACT\s+NOTE""")
private val securityNamePattern = pattern("""Security\s+Name\s*:\s*([^\n]+?)(?=\s+(?:Trade|Settlement|ISIN)\s|\n|$)""")
private val isinFieldPattern = equityScalarFieldPattern("""ISIN\s+Code""")
private val tradeDateFieldPattern = pattern("""Trade\s+Date\s*:\s*([^\n]+)""")
private val settlementDateFieldPattern = pattern("""Settlement\s+Date\s*:\s*([^\n]+)""")
private val sharesFieldPattern = equityScalarFieldPattern("""No\.?\s+of\s+Shares""")
private val sharePriceFieldPattern = equityScalarFieldPattern("""\bPrice""")
private val cdsAccountPattern = equityScalarFieldPattern("""CDS\s+Account\s+No\.""")
private val cdsReferencePattern = equityScalarFieldPattern("""CDS\s+Ref\.\s+No\.""")
private val tradeReportPattern = equityScalarFieldPattern("""Trade\s+Report\s+ID""")
private val currencyNoticePattern = pattern("""All\s+figures\s+are\s+in\s+([^\n]*?)$equityFieldEnd""")
private val currencyFieldPattern = equityScalarFieldPattern("""\b(?:Settlement\s+)?Currency""")
private val exchangeNoticePattern = equityScalarFieldPattern("""Exchange""")
private val supportedRwfNoticePattern = pattern("""RWF[.;]?""")
private val supportedRseNoticePattern = pattern("""RSE[.;]?""")

// A separated sign must not be discarded when taking the last amount token.
private val separatedAmountSignPattern = pattern("""[+-]\s+\d""")
private val amountTokenSeparator = Regex("\\s+")
// Supported charge columns contain numeric quantities/rates and optional Rwandan-franc labels.
// Admit the whole row so taking its final amount cannot silently discard a foreign currency.
private val equityChargeRowPattern = pattern("""(?:(?:RWF|FRW)\b|[\d.,%@\s])*""")

// Read and serialize charge fields in this order to preserve missing-field and JSON ordering.
private val grossConsiderationPattern = pattern("Gross\\s+Consideration[ \\t]+([^\\n]+)")
private val brokerageCommissionPattern = pattern("Brokerage\\s+Commission[ \\t]+([^\\n]+)")
private val rseTransactionFeePattern = pattern("RSE\\s+Transaction\\s+Fee[ \\t]+([^\\n]+)")
private val csdTransactionLevyPattern = pattern("CSD\\s+Transaction\\s+Levy[ \\t]+([^\\n]+)")
private val cmaTransactionFeePattern = pattern("CMA\\s+Transaction\\s+Fee[ \\t]+([^\\n]+)")
private val totalChargesPattern = pattern("Total\\s+Charges[ \\t]+([^\\n]+)")
private val netAmountPayablePattern = pattern("NET\\s+AMOUNT\\s+PAYABLE[ \\t]+([^\\n]+)")

/** Admit each JSON field once, then reconcile typed numbers without sentinel values. */
fun validateEquityDocument(value: JsonRecord): JsonRecord? {
    val source = value.element()
    val metadata = source.validatedEquityMetadata() ?: return null
    val numbers = source.validatedEquityNumbers() ?: return null
    if (!numbers.hasConsistentEquityAmounts()) {
        return null
    }
    return validatedEquityRecord(metadata, numbers)
}

/** Missing captures remain nullable internally; compatibility placeholders belong to the JSON boundary. */
internal fun parseEquityDocument(raw: String, usedOcr: Boolean): JsonRecord? {
    familyCheck(raw)
    val text = raw.replace("\r", "")
    if (!text.hasSupportedEquityHeader()) {
        return null
    }

    val contract = text.readEquityContractFields()
    val charges = text.readEquityChargeRows()
    val missing = mutableListOf<String>()
    // Charge errors precede missing identity, date and quantity fields in the review.
    charges.appendMissingFields(missing)
    contract.appendMissingFields(missing)

    // Check notices after captures so duplicate-label conflicts are not hidden by missing notices.
    if (!text.hasRwfRseNotices()) {
        return null
    }

    val fields = contract.toReviewRecord(charges)
    val warnings = fields.equityReviewWarnings(missing, usedOcr)
    return JsonRecord()
        .put("kind", "equity")
        .put("parser", bkPurchase())
        .put("fields", fields)
        .put("missingFields", missing)
        .put("warnings", warnings)
        .put("usedOcr", usedOcr)
}

/** Optional reference fields retain their admitted empty-string representation. */
private data class EquityReferences(
    val broker: String,
    val contractNote: String,
    val cdsAccountNo: String,
    val cdsReference: String,
    val tradeReportId: String,
)

private data class EquityMetadata(
    val securityName: String,
    val isin: String,
    val ticker: String,
    val tradeDate: String,
    val settlementDate: String,
    val references: EquityReferences,
)

/** Created only after JSON type, finiteness and range admission; quantities remain Double. */
private data class EquityNumbers(
    val shares: Double,
    val pricePerShare: Double,
    val grossConsideration: Double,
    val brokerageCommission: Double,
    val rseTransactionFee: Double,
    val csdTransactionLevy: Double,
    val cmaTransactionFee: Double,
    val totalCharges: Double,
    val netAmountPayable: Double,
)

/** A proposal can have missing or invalid values; it is not a validated purchase. */
private data class ParsedEquityContract(
    val securityName: String?,
    val isin: String?,
    val ticker: String?,
    val tradeDate: String?,
    val settlementDate: String?,
    val shares: Double?,
    val pricePerShare: Double?,
    val references: EquityReferences,
)

private data class ParsedEquityCharges(
    val grossConsideration: Double?,
    val brokerageCommission: Double?,
    val rseTransactionFee: Double?,
    val csdTransactionLevy: Double?,
    val cmaTransactionFee: Double?,
    val totalCharges: Double?,
    val netAmountPayable: Double?,
)

private fun JsonObject.validatedEquityMetadata(): EquityMetadata? {
    val securityName = validatedEquityText("securityName", MAX_SECURITY_NAME_LENGTH, true) ?: return null
    val isin = validatedEquityText("isin", MAX_ISIN_LENGTH, true) ?: return null
    val ticker = validatedEquityText("ticker", MAX_TICKER_LENGTH, true) ?: return null
    val references = validatedEquityReferences() ?: return null
    if (
        !tickerPattern.matches(ticker) ||
            !isinPattern.matches(isin) ||
            equitySourceTextOrNull("exchange") != "RSE" ||
            equitySourceTextOrNull("currency") != "RWF" ||
            equitySourceTextOrNull("instrumentType") != "equity"
    ) {
        return null
    }

    // Raw canonical YYYY-MM-DD strings sort chronologically without a time-zone conversion.
    // Unlike identity/reference text, they are not trimmed.
    val tradeDate = equitySourceTextOrNull("tradeDate") ?: return null
    if (!validDocumentDate(tradeDate)) {
        return null
    }
    val settlementDate = equitySourceTextOrNull("settlementDate") ?: return null
    if (!validDocumentDate(settlementDate) || settlementDate < tradeDate) {
        return null
    }
    return EquityMetadata(
        securityName = securityName,
        isin = isin,
        ticker = ticker,
        tradeDate = tradeDate,
        settlementDate = settlementDate,
        references = references,
    )
}

private fun JsonObject.validatedEquityReferences(): EquityReferences? {
    return EquityReferences(
        broker = validatedEquityText("broker", MAX_REFERENCE_LENGTH) ?: return null,
        contractNote = validatedEquityText("contractNote", MAX_REFERENCE_LENGTH) ?: return null,
        cdsAccountNo = validatedEquityText("cdsAccountNo", MAX_REFERENCE_LENGTH) ?: return null,
        cdsReference = validatedEquityText("cdsReference", MAX_REFERENCE_LENGTH) ?: return null,
        tradeReportId = validatedEquityText("tradeReportId", MAX_REFERENCE_LENGTH) ?: return null,
    )
}

private fun JsonObject.validatedEquityText(
    key: String,
    maxLength: Int,
    required: Boolean = false,
): String? {
    val text =
        when (val raw = this[key]) {
            null,
            JsonNull -> ""
            is JsonPrimitive -> if (raw.isString) raw.content.trim() else return null
            else -> return null
        }
    return text.takeIf { it.length <= maxLength && (!required || it.isNotEmpty()) }
}

private fun JsonObject.equitySourceTextOrNull(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.validatedEquityNumbers(): EquityNumbers? {
    return EquityNumbers(
        shares = validatedEquityNumber("shares") ?: return null,
        pricePerShare = validatedEquityNumber("pricePerShare") ?: return null,
        grossConsideration = validatedEquityNumber("grossConsideration") ?: return null,
        brokerageCommission = validatedEquityNumber("brokerageCommission") ?: return null,
        rseTransactionFee = validatedEquityNumber("rseTransactionFee") ?: return null,
        csdTransactionLevy = validatedEquityNumber("csdTransactionLevy") ?: return null,
        cmaTransactionFee = validatedEquityNumber("cmaTransactionFee") ?: return null,
        totalCharges = validatedEquityNumber("totalCharges") ?: return null,
        netAmountPayable = validatedEquityNumber("netAmountPayable") ?: return null,
    )
}

private fun JsonObject.validatedEquityNumber(key: String): Double? {
    val raw = this[key] as? JsonPrimitive ?: return null
    if (raw.isString) {
        return null
    }
    val number = raw.doubleOrNull ?: return null
    return number.takeIf { it.isFinite() && it in 0.0..MAX_EQUITY_NUMBER }
}

/** Preserve calculation grouping and short-circuit order, including the original Double tolerance. */
private fun EquityNumbers.hasConsistentEquityAmounts(): Boolean {
    if (
        shares % 1 != 0.0 ||
            shares <= 0 ||
            pricePerShare <= 0 ||
            abs(cents(shares * pricePerShare) - grossConsideration) > TOTAL_RECONCILIATION_TOLERANCE_RWF ||
            abs(
                cents(
                    brokerageCommission + rseTransactionFee + csdTransactionLevy + cmaTransactionFee,
                ) - totalCharges,
            ) > TOTAL_RECONCILIATION_TOLERANCE_RWF ||
            abs(cents(grossConsideration + totalCharges) - netAmountPayable) > TOTAL_RECONCILIATION_TOLERANCE_RWF
    ) {
        return false
    }
    return true
}

/** Keep normalized purchase fields and Double numeric values in their existing JSON order. */
private fun validatedEquityRecord(metadata: EquityMetadata, numbers: EquityNumbers): JsonRecord =
    JsonRecord()
        .put("instrumentType", "equity")
        .put("securityName", metadata.securityName)
        .put("isin", metadata.isin)
        .put("ticker", metadata.ticker)
        .put("exchange", "RSE")
        .put("currency", "RWF")
        .put("tradeDate", metadata.tradeDate)
        .put("settlementDate", metadata.settlementDate)
        .put("shares", numbers.shares)
        .put("pricePerShare", numbers.pricePerShare)
        .put("grossConsideration", numbers.grossConsideration)
        .put("brokerageCommission", numbers.brokerageCommission)
        .put("rseTransactionFee", numbers.rseTransactionFee)
        .put("csdTransactionLevy", numbers.csdTransactionLevy)
        .put("cmaTransactionFee", numbers.cmaTransactionFee)
        .put("totalCharges", numbers.totalCharges)
        .put("netAmountPayable", numbers.netAmountPayable)
        .put("broker", metadata.references.broker)
        .put("contractNote", metadata.references.contractNote)
        .put("cdsAccountNo", metadata.references.cdsAccountNo)
        .put("cdsReference", metadata.references.cdsReference)
        .put("tradeReportId", metadata.references.tradeReportId)
        .put("status", "active")
        .put("notes", "")

private fun String.hasSupportedEquityHeader(): Boolean =
    brokerHeaderPattern.containsMatchIn(this) &&
        purchaseContractHeaderPattern.findAll(this).count() == EXPECTED_PURCHASE_CONTRACT_COUNT &&
        !saleContractHeaderPattern.containsMatchIn(this)

private fun String.readEquityContractFields(): ParsedEquityContract {
    fun captureField(regex: Regex): String {
        return capture(this, regex)
    }

    // Capture in the original order so conflicting labels retain their existing error precedence.
    val contractNote = captureField(contractNotePattern)
    val securityName = captureField(securityNamePattern).takeIf { it.isNotEmpty() }
    val isin = captureField(isinFieldPattern).uppercase().takeIf { it.isNotEmpty() }
    val tradeDate = equityDate(captureField(tradeDateFieldPattern))
    val settlementDate = equityDate(captureField(settlementDateFieldPattern))
    val shares = documentNumber(captureField(sharesFieldPattern))
    val pricePerShare = documentNumber(captureField(sharePriceFieldPattern))
    val cdsAccountNo = captureField(cdsAccountPattern)
    val cdsReference = captureField(cdsReferencePattern)
    val tradeReportId = captureField(tradeReportPattern)
    val ticker = isin?.let(rseTickersByIsin::get)

    return ParsedEquityContract(
        securityName = securityName,
        isin = isin,
        ticker = ticker,
        tradeDate = tradeDate,
        settlementDate = settlementDate,
        shares = shares,
        pricePerShare = pricePerShare,
        references =
            EquityReferences(
                broker = "BK Capital",
                contractNote = contractNote,
                cdsAccountNo = cdsAccountNo,
                cdsReference = cdsReference,
                tradeReportId = tradeReportId,
            ),
    )
}

/** English broker dates become calendar dates without consulting the device locale or time zone. */
private fun equityDate(text: String): String? {
    val m = equityDatePattern.find(text) ?: return null
    return isoDocumentDate(
        m.groupValues[DATE_YEAR_GROUP_INDEX].toInt(),
        documentMonths.indexOf(m.groupValues[DATE_MONTH_GROUP_INDEX].lowercase().take(MONTH_ABBREVIATION_LENGTH)) + 1,
        m.groupValues[DATE_DAY_GROUP_INDEX].toInt(),
        bounded = false,
    )
}

private fun String.readEquityChargeRows(): ParsedEquityCharges =
    ParsedEquityCharges(
        grossConsideration = equityChargeAmount(capture(this, grossConsiderationPattern)),
        brokerageCommission = equityChargeAmount(capture(this, brokerageCommissionPattern)),
        rseTransactionFee = equityChargeAmount(capture(this, rseTransactionFeePattern)),
        csdTransactionLevy = equityChargeAmount(capture(this, csdTransactionLevyPattern)),
        cmaTransactionFee = equityChargeAmount(capture(this, cmaTransactionFeePattern)),
        totalCharges = equityChargeAmount(capture(this, totalChargesPattern)),
        netAmountPayable = equityChargeAmount(capture(this, netAmountPayablePattern)),
    )

private fun equityChargeAmount(row: String): Double? {
    if (separatedAmountSignPattern.containsMatchIn(row) || !equityChargeRowPattern.matches(row)) {
        return null
    }
    return documentNumber(
        row.trim().split(amountTokenSeparator).lastOrNull(),
    )
}

private fun ParsedEquityCharges.appendMissingFields(missing: MutableList<String>) {
    if (grossConsideration == null) {
        missing.add("gross consideration")
    }
    if (brokerageCommission == null) {
        missing.add("brokerage commission")
    }
    if (rseTransactionFee == null) {
        missing.add("rse transaction fee")
    }
    if (csdTransactionLevy == null) {
        missing.add("csd transaction levy")
    }
    if (cmaTransactionFee == null) {
        missing.add("cma transaction fee")
    }
    if (totalCharges == null) {
        missing.add("total charges")
    }
    if (netAmountPayable == null) {
        missing.add("net amount payable")
    }
}

private fun ParsedEquityContract.appendMissingFields(missing: MutableList<String>) {
    if (securityName.isMissingEquityText()) {
        missing.add("security name")
    }
    if (isin.isMissingEquityText()) {
        missing.add("ISIN")
    }
    if (ticker.isMissingEquityText()) {
        missing.add("ticker")
    }
    if (tradeDate.isMissingEquityText()) {
        missing.add("trade date")
    }
    if (settlementDate.isMissingEquityText()) {
        missing.add("settlement date")
    }
    if (shares == null || shares == 0.0) {
        missing.add("number of shares")
    }
    if (pricePerShare == null || pricePerShare == 0.0) {
        missing.add("share price")
    }
}

/** Legacy review rules also treat nonblank numeric-zero identity text as missing. */
private fun String?.isMissingEquityText(): Boolean = this == null || isEmpty() || toDoubleOrNull() == 0.0

/** Only the external review schema uses integer zero to represent an unread number. */
private fun Double?.toReviewNumber(): Number = if (this == null) UNPARSED_NUMBER_DEFAULT else this

private fun ParsedEquityContract.toReviewRecord(charges: ParsedEquityCharges): JsonRecord =
    JsonRecord()
        .put("instrumentType", "equity")
        .put("exchange", "RSE")
        .put("currency", "RWF")
        .put("status", "active")
        .put("notes", "")
        .put("contractNote", references.contractNote)
        .put("securityName", securityName.orEmpty())
        .put("isin", isin.orEmpty())
        .put("tradeDate", tradeDate.orEmpty())
        .put("settlementDate", settlementDate.orEmpty())
        .put("shares", shares.toReviewNumber())
        .put("pricePerShare", pricePerShare.toReviewNumber())
        .put("broker", references.broker)
        .put("cdsAccountNo", references.cdsAccountNo)
        .put("cdsReference", references.cdsReference)
        .put("tradeReportId", references.tradeReportId)
        .put("ticker", ticker.orEmpty())
        .put("grossConsideration", charges.grossConsideration.toReviewNumber())
        .put("brokerageCommission", charges.brokerageCommission.toReviewNumber())
        .put("rseTransactionFee", charges.rseTransactionFee.toReviewNumber())
        .put("csdTransactionLevy", charges.csdTransactionLevy.toReviewNumber())
        .put("cmaTransactionFee", charges.cmaTransactionFee.toReviewNumber())
        .put("totalCharges", charges.totalCharges.toReviewNumber())
        .put("netAmountPayable", charges.netAmountPayable.toReviewNumber())

private fun String.hasRwfRseNotices(): Boolean {
    val currencies = currencyNoticePattern.findAll(this).map { it.groupValues[1].trim() }.toList()
    val currencyFields = currencyFieldPattern.findAll(this).map { it.groupValues[1].trim() }
    val exchanges = exchangeNoticePattern.findAll(this).map { it.groupValues[1].trim() }.toList()
    // One supported notice cannot override another printed currency or market declaration.
    return currencies.isNotEmpty() &&
        currencies.all(supportedRwfNoticePattern::matches) &&
        currencyFields.all(supportedRwfNoticePattern::matches) &&
        exchanges.isNotEmpty() &&
        exchanges.all(supportedRseNoticePattern::matches)
}

private fun JsonRecord.equityReviewWarnings(missing: List<String>, usedOcr: Boolean): List<String> {
    val warnings = mutableListOf<String>()
    if (usedOcr) {
        warnings.add("Text recognition was used. Check every number against your PDF.")
    }
    // Reuse purchase acceptance validation so proposal warnings cannot diverge from saving rules.
    if (missing.isEmpty() && validateEquityDocument(this) == null) {
        warnings.add("The extracted totals or dates do not agree. Correct them before saving.")
    }
    return warnings
}
