package dev.orestegabo.portfolio.investments

import kotlin.math.floor
import kotlinx.datetime.LocalDate

private const val MIN_DOCUMENT_DECIMALS = 1
private const val MAX_DOCUMENT_DECIMALS = 6
private const val MAX_SCALED_DOCUMENT_UNITS = 9_007_199_254_740_991L
private const val MAX_DOCUMENT_NUMBER = 1e13
private const val FIRST_BOUNDED_DOCUMENT_YEAR = 2000
private const val LAST_BOUNDED_DOCUMENT_YEAR = 2199
private const val PARSER_VERSION = 1

private val canonicalDocumentDatePattern = Regex("""\d{4}-\d{2}-\d{2}""")
private val documentNumberPatterns =
    (MIN_DOCUMENT_DECIMALS..MAX_DOCUMENT_DECIMALS).associateWith { decimals ->
        Regex("^(?:\\d+|\\d{1,3}(?:,\\d{3})+)(?:\\.\\d{1,$decimals})?$")
    }
private val applicationFamilyPattern = pattern("""TREASURY\s+BOND\s+APPLICATION\s+FORM""")
private val statementFamilyPattern = pattern("""\bCLIENT\s+STATEMENT\b""")
private val equityFamilyPattern = pattern("""\bEQUITY\s+(?:PURCHASE|SALE)\s+CONTRACT\s+NOTE\b""")
private val bondResultsFamilyPattern = pattern("""\b(?:INVESTOR\s+RESULTS|SUMMARY\s+MARKET\s+RESULTS)\b""")
private val investorResultsPattern = pattern("""INVESTOR\s+RESULTS""")
private val summaryResultsPattern = pattern("""SUMMARY\s+MARKET\s+RESULTS""")

/** Recognizes supported layouts, not a PDF's authenticity or its signer's identity. */
class DocumentParseException(val code: String = "not_bond_result") :
    IllegalArgumentException("Could not recognize this investment document.")

/** Common Regex syntax; retain explicit options rather than depending on a platform's defaults. */
internal fun pattern(source: String, multiline: Boolean = false) =
    Regex(
        source,
        if (multiline) {
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
        } else {
            setOf(RegexOption.IGNORE_CASE)
        },
    )

internal fun String.matchesPattern(source: String) = pattern(source).containsMatchIn(this)

internal fun capture(text: String, expression: String): String = capture(text, pattern(expression))

/** Reuse compiled patterns while preserving duplicate-value ambiguity checks. */
internal fun capture(text: String, expression: Regex): String {
    val values = expression.findAll(text).map { it.groupValues[1].trim() }.toList()
    if (values.map { it.uppercase() }.distinct().size > 1) {
        throw DocumentParseException()
    }
    return values.firstOrNull().orEmpty()
}

/** Recognizing one family never permits merging multiple investor/auction records into one import. */
internal fun familyCheck(text: String) {
    val families =
        listOf(
            applicationFamilyPattern.containsMatchIn(text),
            statementFamilyPattern.containsMatchIn(text),
            equityFamilyPattern.containsMatchIn(text),
            bondResultsFamilyPattern.containsMatchIn(text),
        )
    if (
        families.count { it } > 1 ||
            investorResultsPattern.findAll(text).count() > 1 ||
            summaryResultsPattern.findAll(text).count() > 1 ||
            investorResultsPattern.containsMatchIn(text) && summaryResultsPattern.containsMatchIn(text)
    ) {
        throw DocumentParseException()
    }
}

internal fun parserIdentity(institution: String, type: String, format: String) =
    JsonRecord()
        .put("institution", institution)
        .put("documentType", type)
        .put("format", format)
        .put("version", PARSER_VERSION)

internal fun bnrInvestor() = parserIdentity("BNR", "bond-confirmation", "investor-results")

internal fun bnrIssuance() =
    parserIdentity("BNR", InvestmentDocumentKind.BOND_ISSUANCE.wireValue, "summary-market-results")

internal fun bkPurchase() = parserIdentity("BK Capital", "equity-purchase", "rse-purchase-contract-note")

internal fun bkStatement() =
    parserIdentity("BK Capital", InvestmentDocumentKind.STATEMENT.wireValue, "rwf-client-statement")

/**
 * Legacy common-Kotlin arithmetic, retained from the former reference engine. Keep literal floor(number + .5),
 * including signed-zero and large-Double behavior. kotlin.math.round uses ties-to-even and is not an equivalent
 * replacement.
 */
internal fun roundUsingHalfOffset(number: Double) = floor(number + .5)

/** Existing two-decimal parser/projection rule; distinct from roundedMoney's policy. */
internal fun cents(number: Double) = roundUsingHalfOffset(number * 100) / 100

/** A canonical calendar date, with no device time zone or time-of-day conversion. */
internal fun validDocumentDate(value: String): Boolean =
    canonicalDocumentDatePattern.matches(value) &&
        runCatching { LocalDate.parse(value).toString() == value }.getOrDefault(false)

// Supported documents spell months in English; do not infer them from the device locale.
internal val documentMonths =
    listOf(
        "jan",
        "feb",
        "mar",
        "apr",
        "may",
        "jun",
        "jul",
        "aug",
        "sep",
        "oct",
        "nov",
        "dec",
    )

/** The historical year window is enabled by default; equity contracts deliberately pass bounded=false. */
internal fun isoDocumentDate(year: Int, month: Int, day: Int, bounded: Boolean = true): String? {
    if (bounded && year !in FIRST_BOUNDED_DOCUMENT_YEAR..LAST_BOUNDED_DOCUMENT_YEAR) {
        return null
    }
    return runCatching { LocalDate(year, month, day).toString() }.getOrNull()
}

/**
 * Supported source tokens use comma grouping and a dot decimal, independent of device locale. The scaled-unit cap
 * preserves legacy Double interoperability, not decimal-exact later arithmetic.
 */
fun documentNumber(token: String?, decimals: Int = 2): Double? {
    if (
        decimals !in MIN_DOCUMENT_DECIMALS..MAX_DOCUMENT_DECIMALS ||
            token == null ||
            !documentNumberPatterns.getValue(decimals).matches(token)
    ) {
        return null
    }
    val plain = token.replace(",", "")
    val parts = plain.split('.')
    val units = (parts[0] + parts.getOrElse(1) { "" }.padEnd(decimals, '0')).toLongOrNull() ?: return null
    val value = plain.toDoubleOrNull() ?: return null
    return value.takeIf {
        units <= MAX_SCALED_DOCUMENT_UNITS && it.isFinite() && it <= MAX_DOCUMENT_NUMBER
    }
}

object InvestmentDocumentRules {
    fun parse(text: String, usedOcr: Boolean = false): JsonRecord {
        familyCheck(text)
        parseBondApplicationDocument(text, usedOcr)?.let {
            return it
        }
        parseStatement(text, usedOcr)?.let {
            return it
        }
        parseIssuance(text, usedOcr)?.let {
            return it
        }
        val equity = parseEquity(text, usedOcr)
        val bond = parseBond(text, usedOcr)
        val isBond = recognizedBond(bond, text)
        if (equity != null && !isBond) return equity
        if (isBond && equity == null) {
            return JsonRecord().put("kind", InvestmentDocumentKind.BOND.wireValue).also { target ->
                bond.element().forEach { (key, value) -> target.put(key, value) }
            }
        }
        throw DocumentParseException()
    }

    fun parseBond(text: String, usedOcr: Boolean = false) = parseBondDocument(text, usedOcr)

    fun parseIssuance(text: String, usedOcr: Boolean = false) = parseIssuanceDocument(text, usedOcr)

    fun parseEquity(text: String, usedOcr: Boolean = false) = parseEquityDocument(text, usedOcr)

    fun parseStatement(text: String, usedOcr: Boolean = false) = parseStatementDocument(text, usedOcr)
}
