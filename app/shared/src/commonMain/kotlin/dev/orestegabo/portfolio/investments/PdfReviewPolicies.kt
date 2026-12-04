package dev.orestegabo.portfolio.investments

/** Exact wire interpretation only. Unknown input stays unknown; reading a proposal never rewrites its JSON. */
internal val JsonRecord.documentKind: InvestmentDocumentKind?
    get() = InvestmentDocumentKind.fromWireOrNull(text("kind"))

/** Account purchase admission. Financial matching/save rules remain at their existing boundaries. */
internal fun validatePurchasePdfReview(review: JsonRecord, bondOnly: Boolean, expectedStatement: JsonRecord?) {
    val kind = review.documentKind
    // Statements have their own review and do not confirm the purchase that opened the picker.
    if (kind == InvestmentDocumentKind.STATEMENT) return
    val publicIssuance = kind == InvestmentDocumentKind.BOND_ISSUANCE
    require(!bondOnly || kind == InvestmentDocumentKind.BOND || publicIssuance) { "Use a BNR bond confirmation PDF." }
    val target = expectedStatement ?: return
    if (publicIssuance && target.documentKind == InvestmentDocumentKind.BOND) return
    require(statementConfirmationMatches(target, review)) {
        "This PDF does not match the statement purchase. Choose its confirmation document."
    }
}

/** Guest imports support personal allocations/contracts, including incomplete fields for review. */
internal fun validateGuestPdfReview(review: JsonRecord) {
    require(review.documentKind in listOf(InvestmentDocumentKind.BOND, InvestmentDocumentKind.EQUITY)) { "unsupported" }
    require(review.optJSONObject("fields") != null) { "missing review fields" }
}
