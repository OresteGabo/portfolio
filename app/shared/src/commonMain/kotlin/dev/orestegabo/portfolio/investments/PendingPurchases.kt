package dev.orestegabo.portfolio.investments

import kotlinx.datetime.LocalDate

const val PendingBondCommission = 11_000.0

/** Submitted requests enter portfolio projections at recorded amounts until confirmed. */
fun pendingBondInput(issue: JsonRecord, amount: Double, recorded: LocalDate): JsonRecord {
    require(validTreasuryPrincipal(amount)) { "Use an amount in RWF 100,000 increments." }
    val settlement = calendarDate(issue.text("settlementDate")) ?: error("This bond has no settlement date yet.")
    val maturity = calendarDate(issue.text("maturityDate")) ?: error("This bond has no maturity date yet.")
    require(maturity > recorded && maturity > settlement) { "Choose a bond that has not matured." }
    require(issue.text("title").isNotBlank() && issue.optDouble("tenorYears", 0.0) > 0) { "Choose a published bond." }
    return JsonRecord()
        .put("instrumentType", "treasury")
        .put("issuer", "Government of Rwanda")
        .put("currency", "RWF")
        .put("market", "primary")
        .put("bondName", calendarBondName(issue))
        .put("isin", issue.text("isin"))
        .put("purchaseDate", recorded.toString())
        .put("settlementDate", settlement.toString())
        .put("maturityDate", maturity.toString())
        .put("tenorYears", issue.optDouble("tenorYears"))
        .put("faceValue", amount)
        // Provisional terms for valuation; actual price and coupon replace them on confirmation.
        .put("pricePercent", 100)
        .put("couponRate", 0)
        .put("couponFrequency", 2)
        .put("withholdingTaxRate", .05)
        .put("firstCouponDate", "")
        .put("couponDates", JsonList())
        .put("scheduleConfidence", "estimated")
        .put("accruedInterestPaid", 0)
        .put("feesPaid", PendingBondCommission)
        .put("broker", "")
        .put("accountReference", "")
        .put("sourceUrl", "")
        .put("status", InvestmentStatus.SUBMITTED.wireValue)
        .put(
            "notes",
            "Pending application. Allocation, executed price and coupon are unconfirmed; stored price is provisional.",
        )
}

fun needsPersonalConfirmation(purchase: JsonRecord) =
    InvestmentStatus.fromWireOrNull(purchase.text("status")) == InvestmentStatus.SUBMITTED ||
        purchase.text("confirmationMethod") == "manual" && purchase.text("confirmationDocumentId").isBlank()

fun pendingMatchesConfirmation(pending: JsonRecord, confirmed: JsonRecord): Boolean =
    needsPersonalConfirmation(pending) &&
        pending.text("currency") == confirmed.text("currency") &&
        pending.text("settlementDate") == confirmed.text("settlementDate") &&
        pending.text("maturityDate") == confirmed.text("maturityDate") &&
        (pending.text("isin").isBlank() ||
            pending.text("isin").uppercase().removeSuffix("/MN") ==
                confirmed.text("isin").uppercase().removeSuffix("/MN")) &&
        confirmed.optDouble("faceValue", 0.0) > 0 &&
        confirmed.optDouble("faceValue", 0.0) <= pending.optDouble("faceValue", 0.0)

fun importedPurchaseInput(review: JsonRecord): JsonRecord {
    require(review.optJSONArray("missingFields")?.length() == 0) {
        "Some details could not be read. Try a clearer PDF."
    }
    val warnings = review.optJSONArray("warnings")
    require(
        warnings == null ||
            (0 until warnings.length()).none { index ->
                val text = warnings.getString(index)
                text.contains("differs", true) ||
                    text.contains("do not agree", true) ||
                    text.contains("unambiguously", true) ||
                    text.contains("coupon dates were invalid", true)
            },
    ) {
        "The PDF figures could not be verified. Try another confirmation PDF."
    }
    val body =
        JsonRecord(requireNotNull(review.optJSONObject("fields")) { "No purchase details were found." }.toString())
    if (review.documentKind == InvestmentDocumentKind.BOND) {
        require(
            body.text("issuer") == "Government of Rwanda" &&
                body.text("bondName").isNotBlank() &&
                body.text("isin").isNotBlank(),
        ) {
            "Use a BNR bond confirmation PDF."
        }
        val dates =
            listOf("purchaseDate", "settlementDate", "maturityDate", "firstCouponDate").associateWith {
                LocalDate.parse(body.text(it))
            }
        require(
            dates.getValue("settlementDate") >= dates.getValue("purchaseDate") &&
                dates.getValue("maturityDate") > dates.getValue("settlementDate"),
        ) {
            "The PDF dates could not be verified."
        }
        require(
            validTreasuryPrincipal(body.optDouble("faceValue", 0.0)) &&
                body.optDouble("pricePercent", 0.0).let { it.isFinite() && it > 0 && it <= 1000 } &&
                body.has("couponRate") &&
                body.optDouble("couponRate").let { it.isFinite() && it in 0.0..1.0 } &&
                body.optDouble("tenorYears", 0.0).let { it.isFinite() && it > 0 && it <= 100 },
        ) {
            "Some figures could not be read. Try a clearer PDF."
        }
        body.put("instrumentType", "treasury").put("currency", "RWF").put("market", "primary")
        if (!body.has("withholdingTaxRate")) body.put("withholdingTaxRate", .05)
        require(body.optDouble("withholdingTaxRate").let { it.isFinite() && it in 0.0..1.0 }) {
            "Check the withholding rate."
        }
        listOf("accruedInterestPaid", "feesPaid").forEach { if (!body.has(it)) body.put(it, 0) }
        body.put("notes", "").put("sourceUrl", "").put("accountReference", "")
    } else {
        require(review.documentKind == InvestmentDocumentKind.EQUITY) { "Unsupported purchase document." }
    }
    return body.put("status", InvestmentStatus.ACTIVE.wireValue)
}

/** Keep the recorded commission once; the PDF supplies the final allocation and terms. */
fun completePendingPurchase(review: JsonRecord, pending: JsonRecord?): JsonRecord {
    val confirmed = importedPurchaseInput(review)
    if (pending != null) {
        require(pendingMatchesConfirmation(pending, confirmed)) { "This PDF does not match the pending purchase." }
        if (pending.text("applicationFormDocumentId").isBlank())
            confirmed.put("feesPaid", pending.optDouble("feesPaid", 0.0))
        // Confirmation PDFs do not currently state investor-specific tax. Keep the saved choice.
        if (pending.has("withholdingTaxRate") && review.optJSONObject("fields")?.has("withholdingTaxRate") != true) {
            val tax = pending.optDouble("withholdingTaxRate")
            require(tax.isFinite() && tax in 0.0..1.0) { "Check the withholding rate." }
            confirmed.put("withholdingTaxRate", tax)
        }
    }
    return confirmed
}

/** Published security identity takes precedence over a calendar's descriptive auction title. */
internal fun calendarBondName(issue: JsonRecord): String = issue.text("bondName").ifBlank { issue.text("title") }

/** Resolve old descriptive pending names without rewriting saved allocations or confirmed records. */
internal fun pendingBondDisplayName(purchase: JsonRecord, calendar: List<JsonRecord>): String {
    val saved = purchase.text("bondName")
    if (
        InvestmentStatus.fromWireOrNull(purchase.text("status")) != InvestmentStatus.SUBMITTED ||
            purchase.text("issuer") != "Government of Rwanda" ||
            purchase.text("currency") != "RWF"
    )
        return saved
    val issue =
        calendar.singleOrNull {
            it.text("settlementDate").isNotBlank() &&
                it.text("settlementDate") == purchase.text("settlementDate") &&
                it.text("maturityDate").isNotBlank() &&
                it.text("maturityDate") == purchase.text("maturityDate") &&
                it.optDouble("tenorYears") == purchase.optDouble("tenorYears")
        } ?: return saved
    val descriptive =
        saved.isBlank() ||
            saved == issue.text("title") ||
            saved.startsWith("New ", ignoreCase = true) ||
            saved.startsWith("Reopen ", ignoreCase = true)
    return if (descriptive) issue.text("bondName").ifBlank { saved } else saved
}
