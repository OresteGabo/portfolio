package dev.orestegabo.portfolio.investments

import kotlin.test.*

class ShareContractReconciliationTest {
    @Test
    fun unknownSecuritiesNeverBecomeEqualJustBecauseBothCatalogueLookupsFail() {
        val saved = purchase().put("ticker", "FUTURE").put("isin", "RW-FUTURE-001")
        assertTrue(sameShareContractSecurity(saved, JsonRecord(saved.toString())))
        assertFalse(sameShareContractSecurity(saved, JsonRecord(saved.toString()).put("isin", "RW-FUTURE-002")))
        assertFalse(sameShareContractSecurity(saved, JsonRecord(saved.toString()).put("ticker", "OTHER")))
        assertFalse(sameShareContractSecurity(saved, JsonRecord(saved.toString()).put("currency", "USD")))
        assertFalse(sameShareContractSecurity(saved, JsonRecord(saved.toString()).put("currency", "rwf")))
    }

    @Test
    fun sourceReferenceCaseChangesAreReviewedInsteadOfSilentlyDiscarded() {
        val saved = purchase().put("cdsReference", "REF/a123")
        val incoming = purchase().put("cdsReference", "REF/A123")
        assertEquals(listOf(ShareContractField.CDS_REFERENCE), shareContractChangedFields(saved, incoming))
        assertTrue(sameShareContractSecurity(saved, incoming))
    }

    private fun purchase() =
        JsonRecord()
            .put("id", "saved")
            .put("isin", "RW000A1H63N6")
            .put("ticker", "BLR")
            .put("currency", "RWF")
            .put("exchange", "RSE")
            .put("securityName", "Synthetic issuer")
            .put("broker", "BK Capital")
            .put("contractNote", "C-01")
            .put("tradeReportId", "R/01")
            .put("tradeDate", "2026-12-02")
            .put("settlementDate", "2026-12-04")
            .put("shares", 200)
            .put("pricePerShare", 573)
            .put("totalCharges", 1959.65)
            .put("netAmountPayable", 116559.65)

    @Test
    fun correctionsIncludeDatesChargesAndCompleteReferencesButNotUserNotes() {
        val saved = purchase().put("notes", "Keep this").put("createdAt", "old")
        val changed =
            purchase()
                .put("settlementDate", "2026-12-05")
                .put("cdsReference", "REF/456")
                .put("brokerageCommission", 1719)
                .put("notes", "")
        assertEquals(
            listOf(
                ShareContractField.SETTLEMENT_DATE,
                ShareContractField.CDS_REFERENCE,
                ShareContractField.BROKERAGE_COMMISSION,
            ),
            shareContractChangedFields(saved, changed),
        )
        assertTrue(shareContractChangedFields(saved, purchase()).isEmpty())
    }

    @Test
    fun changedDateStillMatchesContractAndChangedReferenceCanMatchReport() {
        assertTrue(sameShareContractReference(purchase(), purchase().put("tradeDate", "2027-01-03")))
        assertTrue(sameShareContractReference(purchase(), purchase().put("contractNote", "REISSUED")))
        assertFalse(sameShareContractReference(purchase(), purchase().put("ticker", "BOK")))
        assertFalse(
            sameShareContractReference(
                purchase(),
                purchase().put("contractNote", "OTHER").put("tradeReportId", "OTHER"),
            ),
        )
    }

    @Test
    fun candidatesUseIsinNotPrintedCompanyNameAndNeverIncludeOtherCurrencies() {
        val saved = purchase()
        val other = purchase().put("id", "other").put("isin", "RW000A2QAPH5")
        assertEquals(
            listOf(saved),
            shareContractCorrectionCandidates(
                purchase().put("securityName", "New printed alias"),
                listOf(saved, other),
            ),
        )
        assertTrue(shareContractCorrectionCandidates(purchase().put("currency", "USD"), listOf(saved)).isEmpty())
    }

    @Test
    fun onlyTheDocumentedBkLegacyAliasCanMatchACanonicalIdentifier() {
        val saved = purchase().put("ticker", "BOK").put("isin", "RW000A1JCYA")
        val incoming = purchase().put("ticker", "BOK").put("isin", "RW000A1JCYA5")
        assertEquals(listOf(saved), shareContractCorrectionCandidates(incoming, listOf(saved)))
        assertTrue(shareContractCorrectionCandidates(incoming.put("isin", "RW000A1JCYA0"), listOf(saved)).isEmpty())
    }
}
