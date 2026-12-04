package dev.orestegabo.portfolio.investments

import kotlin.math.abs
import kotlin.math.round

private const val MAX_SETTLEMENT_AMOUNT = 90_071_992_547_409.0

private fun settlementAmount(value: Double) = value.isFinite() && value in 0.0..MAX_SETTLEMENT_AMOUNT

private fun settlementQuote(value: Double, maximum: Double) =
    value.isFinite() && value in 0.0..maximum && abs(value * 1_000_000 - round(value * 1_000_000)) < .000001

/**
 * Public form terms estimate a settlement, never an allocation or an interest payment already made. A quoted clean
 * price is preferred to an assumed price; a verified auction price takes precedence. Unknown accrued interest stays
 * absent. Components round separately to money precision, matching the backend estimate contract; recorded purchases
 * keep their existing single-rounding formula.
 */
fun bondSettlementEstimate(
    faceValue: Double,
    terms: JsonRecord,
    documentId: String,
    fees: Double = 0.0,
    pricePercent: Double = 100.0,
    paidAccruedInterest: Double = 0.0,
    priceConfirmed: Boolean = false,
): JsonRecord? {
    if (
        !validTreasuryPrincipal(faceValue) ||
            faceValue > 1e13 ||
            !documentId.matches(Regex("[A-Za-z0-9_-]{1,160}")) ||
            !validDocumentDate(terms.text("settlementDate")) ||
            terms.text("currency").let {
                it.isNotBlank() && SupportedCurrency.fromCodeOrNull(it) != SupportedCurrency.RWF
            } ||
            !settlementAmount(fees) ||
            !settlementAmount(paidAccruedInterest) ||
            !settlementQuote(pricePercent, 1000.0) ||
            pricePercent <= 0
    )
        return null
    val quote = terms.optDouble("accruedInterestPer100").takeIf { settlementQuote(it, 100.0) }
    val clean = terms.optDouble("cleanPricePercent").takeIf { settlementQuote(it, 1000.0) && it > 0 }
    if (terms.has("accruedInterestPer100") && quote == null || terms.has("cleanPricePercent") && clean == null)
        return null
    if (quote == null && clean == null && paidAccruedInterest <= 0) return null
    val price = if (priceConfirmed) pricePercent else clean ?: pricePercent
    val consideration = decimalAmount(listOf(faceValue, price), 100)
    if (!settlementAmount(consideration)) return null
    val result =
        JsonRecord()
            .put("documentId", documentId)
            .put("currency", SupportedCurrency.RWF.code)
            .put("settlementDate", terms.text("settlementDate"))
            .put("faceValue", faceValue)
            .put("cleanPricePercent", price)
            .put("cleanPriceEstimated", !priceConfirmed && clean == null)
            .put("cleanConsideration", consideration)
            .put("fees", roundedMoney(fees))
    if (quote != null) result.put("accruedInterestPer100", quote)
    val accrued =
        when {
            paidAccruedInterest > 0 -> roundedMoney(paidAccruedInterest)
            quote != null -> decimalAmount(listOf(faceValue, quote), 100)
            else -> return result
        }
    val cash = sumMoney(listOf(consideration, accrued, roundedMoney(fees)))
    if (!settlementAmount(cash)) return null
    return result.put("accruedInterest", accrued).put("cashCost", cash)
}

/**
 * A cached estimate is applicable only to its pending purchase and unchanged recorded costs. Rebuilding the components
 * also prevents an inconsistent or stale total entering portfolio stats.
 */
fun JsonRecord.validBondSettlementEstimate(): JsonRecord? {
    if (
        InvestmentStatus.fromWireOrNull(text("status")) != InvestmentStatus.SUBMITTED ||
            SupportedCurrency.fromCodeOrNull(text("currency")) != SupportedCurrency.RWF ||
            text("issuer") != "Government of Rwanda" ||
            text("market") != "primary"
    )
        return null
    val estimate = optJSONObject("settlementEstimate") ?: return null
    if (
        estimate.text("currency") != text("currency") ||
            estimate.text("settlementDate") != text("settlementDate") ||
            estimate.optDouble("faceValue") != optDouble("faceValue") ||
            text("applicationFormDocumentId").let { it.isNotBlank() && it != estimate.text("documentId") } ||
            estimate.text("cleanPriceEstimated") !in listOf("true", "false")
    )
        return null
    if (
        estimate.optBoolean("cleanPriceEstimated") &&
            estimate.optDouble("cleanPricePercent") != optDouble("pricePercent", 100.0)
    )
        return null
    val terms = JsonRecord().put("settlementDate", estimate.text("settlementDate"))
    if (estimate.has("accruedInterestPer100")) {
        val quote = estimate.optDouble("accruedInterestPer100")
        if (!settlementQuote(quote, 100.0)) return null
        terms.put("accruedInterestPer100", quote)
    }
    val calculated =
        bondSettlementEstimate(
            optDouble("faceValue"),
            terms,
            estimate.text("documentId"),
            fees = optDouble("feesPaid", 0.0),
            pricePercent = estimate.optDouble("cleanPricePercent"),
            paidAccruedInterest = optDouble("accruedInterestPaid", 0.0),
            priceConfirmed = true,
        ) ?: return null
    if (!calculated.has("cashCost")) return null
    for (field in listOf("cleanConsideration", "fees", "accruedInterest", "cashCost")) {
        if (estimate.optDouble(field) != calculated.optDouble(field)) return null
    }
    return estimate
}
