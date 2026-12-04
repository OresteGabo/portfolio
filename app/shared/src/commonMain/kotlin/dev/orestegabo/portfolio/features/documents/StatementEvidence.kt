package dev.orestegabo.portfolio.features.documents

import dev.orestegabo.portfolio.investments.JsonRecord

/** Legacy item state and reconciliation status are different API fields, not interchangeable labels. */
internal enum class StatementItemState(val wireValue: String) {
    RECORDED("recorded"),
    MISSING("missing"),
    REVIEW_REQUIRED("review-required"),
    EVIDENCE("evidence");

    companion object {
        fun fromWireOrNull(value: String?): StatementItemState? = entries.firstOrNull { it.wireValue == value }
    }
}

internal enum class StatementReconciliationStatus(val wireValue: String) {
    MATCHED("matched"),
    UNMATCHED("unmatched"),
    REVIEW_REQUIRED("review-required"),
    EVIDENCE_ONLY("evidence-only");

    companion object {
        fun fromWireOrNull(value: String?): StatementReconciliationStatus? = entries.firstOrNull {
            it.wireValue == value
        }
    }
}

internal enum class StatementDecisionAction(val wireValue: String) {
    LINK("link"),
    CLEAR("clear");

    companion object {
        fun fromWireOrNull(value: String?): StatementDecisionAction? = entries.firstOrNull { it.wireValue == value }
    }
}

internal val JsonRecord.statementItemState: StatementItemState?
    get() = StatementItemState.fromWireOrNull(text("state"))

/**
 * Immutable interpretation of evidence fields. A nonblank unknown status remains unknown; only absent/blank status uses
 * the original legacy-state fallback. This prevents a future server token from silently becoming a confirmed match.
 */
internal class StatementEvidence(row: JsonRecord) {
    val itemState = row.statementItemState
    val statusWireValue =
        row.text("reconciliationStatus").ifBlank {
            when (itemState) {
                StatementItemState.RECORDED -> StatementReconciliationStatus.MATCHED
                StatementItemState.MISSING -> StatementReconciliationStatus.UNMATCHED
                StatementItemState.EVIDENCE -> StatementReconciliationStatus.EVIDENCE_ONLY
                else -> StatementReconciliationStatus.REVIEW_REQUIRED
            }.wireValue
        }
    val reconciliationStatus = StatementReconciliationStatus.fromWireOrNull(statusWireValue)
    // The client knows only the manual capability, not a closed catalogue of automatic matching methods.
    val manuallyMatched = row.text("matchMethod") == "manual"
    val lastDecision = StatementDecisionAction.fromWireOrNull(row.rows("decisions").lastOrNull()?.text("action"))
    val canClearLink = manuallyMatched || lastDecision == StatementDecisionAction.LINK
}
