package dev.orestegabo.portfolio.features.documents

import dev.orestegabo.portfolio.investments.JsonList
import dev.orestegabo.portfolio.investments.JsonRecord
import kotlin.test.*

class StatementEvidenceTest {
    @Test
    fun legacyItemStatesKeepTheirDistinctReconciliationFallbacks() {
        for ((wire, expected) in
            listOf(
                "recorded" to "matched",
                "missing" to "unmatched",
                "review-required" to "review-required",
                "evidence" to "evidence-only",
                "" to "review-required",
                "unknown" to "review-required",
                "RECORDED" to "review-required",
                " missing " to "review-required",
            )) {
            val row = JsonRecord().put("state", wire).readOnlyCopy()
            val before = row.toString()
            val evidence = StatementEvidence(row)
            assertEquals(expected, evidence.statusWireValue)
            assertEquals(StatementReconciliationStatus.fromWireOrNull(expected), evidence.reconciliationStatus)
            assertEquals(wire, row.text("state"))
            assertEquals(before, row.toString())
        }
        assertEquals("review-required", StatementEvidence(JsonRecord()).statusWireValue)
    }

    @Test
    fun explicitUnknownStatusesStayUnknownRatherThanBecomingALegacyMatch() {
        for (wire in
            listOf("matched", "unmatched", "review-required", "evidence-only", "MATCHED", "other", " matched ")) {
            val row = JsonRecord().put("state", "recorded").put("reconciliationStatus", wire)
            val evidence = StatementEvidence(row)
            assertEquals(wire, evidence.statusWireValue)
            assertEquals(StatementReconciliationStatus.fromWireOrNull(wire), evidence.reconciliationStatus)
        }
        for (wire in listOf("", " ", "\n")) {
            val row = JsonRecord().put("state", "recorded").put("reconciliationStatus", wire)
            assertEquals(StatementReconciliationStatus.MATCHED, StatementEvidence(row).reconciliationStatus)
        }
    }

    @Test
    fun onlyAnExactManualMethodOrTheLatestExactLinkAllowsClearing() {
        fun row(method: String, actions: List<String>) =
            JsonRecord()
                .put("matchMethod", method)
                .put("decisions", JsonList(actions.map { JsonRecord().put("action", it) }))

        assertTrue(StatementEvidence(row("manual", emptyList())).canClearLink)
        assertTrue(StatementEvidence(row("manual", listOf("clear"))).canClearLink)
        assertTrue(StatementEvidence(row("", listOf("clear", "link"))).canClearLink)
        assertFalse(StatementEvidence(row("", listOf("link", "clear"))).canClearLink)
        assertFalse(StatementEvidence(row("MANUAL", emptyList())).canClearLink)
        assertFalse(StatementEvidence(row("", listOf("LINK"))).canClearLink)
        assertFalse(StatementEvidence(row("", listOf("unknown"))).canClearLink)
        assertFalse(StatementEvidence(JsonRecord()).canClearLink)
    }

    @Test
    fun knownWireValuesRoundTripAndUnknownTokensAreNotNormalized() {
        for ((wire, expected) in
            listOf(
                "recorded" to StatementItemState.RECORDED,
                "missing" to StatementItemState.MISSING,
                "review-required" to StatementItemState.REVIEW_REQUIRED,
                "evidence" to StatementItemState.EVIDENCE,
            )) {
            assertEquals(expected, StatementItemState.fromWireOrNull(wire))
            assertEquals(wire, expected.wireValue)
        }
        for ((wire, expected) in
            listOf("link" to StatementDecisionAction.LINK, "clear" to StatementDecisionAction.CLEAR)) {
            assertEquals(expected, StatementDecisionAction.fromWireOrNull(wire))
            assertEquals(wire, expected.wireValue)
        }
        for (wire in listOf(null, "", "unknown", "RECORDED", " recorded ")) assertNull(
            StatementItemState.fromWireOrNull(wire),
        )
        for (wire in listOf(null, "", "unknown", "MATCHED", " matched ")) assertNull(
            StatementReconciliationStatus.fromWireOrNull(wire),
        )
        for (wire in listOf(null, "", "unknown", "LINK", " link ")) assertNull(
            StatementDecisionAction.fromWireOrNull(wire),
        )
    }
}
