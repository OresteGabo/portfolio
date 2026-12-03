package dev.orestegabo.portfolio.investments

import kotlin.test.*

class BondApplicationDocumentRulesTest {
    private val form =
        """Markets and Banking Operations Directorate
TREASURY BOND APPLICATION FORM
T-Bond n°: FXD 2/2026/7yrs DATED 16/12/2026
Total Amount of offer: FRW 10 billion
Tenor: 7 years
Reopen date: 16/12/2026
Settlement Date (T+2): 18/12/2026
Settlement Price: Clean price plus Accrued Interest (AI) (AI = FRW 4.865 per FRW 100)
Redemption date: 08/07/2033
Bidder........................
Tender amount: ___________
"""

    @Test
    fun recognizesReopenedAndNewApplicationFormsWithoutCreatingAnAllocation() {
        for (label in listOf("Reopen date", "Issuance date")) {
            val review = InvestmentDocumentRules.parse(form.replace("Reopen date", label))
            assertEquals("bond-application", review.text("kind"))
            val fields = review.getJSONObject("fields")
            assertEquals("2026-12-16", fields.text("issuanceDate"))
            assertEquals("2026-12-18", fields.text("settlementDate"))
            assertEquals("2033-07-08", fields.text("maturityDate"))
            assertEquals(7, fields.optInt("tenorYears"))
            assertEquals("FXD2/2026/7YR", fields.text("bondName"))
            for (key in
                listOf("faceValue", "amountInvested", "couponRate", "pricePercent", "accruedInterestPaid")) assertFalse(
                fields.has(key),
                key,
            )
        }
    }

    @Test
    fun rejectsIncompleteConflictingOrMixedDocuments() {
        for (input in
            listOf(
                form.replace("18/12/2026", "31/02/2026"),
                form.replace("Tenor: 7 years", ""),
                form + "\nIssuance date: 17/12/2026",
                form + "\nEQUITY PURCHASE CONTRACT NOTE",
                form + "\nINVESTOR RESULTS",
            )) {
            assertFailsWith<DocumentParseException> { InvestmentDocumentRules.parse(input) }
        }
    }

    @Test
    fun applicationQuotesRetainUnitPrecisionAndNeverAssumeACleanPrice() {
        val fields = InvestmentDocumentRules.parse(form).getJSONObject("fields")
        assertEquals(4.865, fields.getDouble("accruedInterestPer100"))
        assertFalse(fields.has("cleanPricePercent"))
        for (label in listOf("Clean price", "Clean price (%)", "Clean price (per RWF 100)")) {
            val explicit = InvestmentDocumentRules.parse(form + "\n$label: RWF 99.875%\n").getJSONObject("fields")
            assertEquals(99.875, explicit.getDouble("cleanPricePercent"))
        }
        assertEquals(
            4.865001,
            InvestmentDocumentRules.parse(form.replace("4.865", "4.865001"))
                .getJSONObject("fields")
                .getDouble("accruedInterestPer100"),
        )
        assertEquals(
            0.0,
            InvestmentDocumentRules.parse(form.replace("4.865", "0.000"))
                .getJSONObject("fields")
                .getDouble("accruedInterestPer100"),
        )
    }

    @Test
    fun missingOrMalformedQuotesRemainUnknownAndConflictingQuotesAreRejected() {
        val absent = form.replace("(AI = FRW 4.865 per FRW 100)", "")
        assertFalse(InvestmentDocumentRules.parse(absent).getJSONObject("fields").has("accruedInterestPer100"))
        for (invalid in listOf("-4.865", "4e2", "4.8650001", "101", "4.865%", "4,86")) {
            assertFalse(
                InvestmentDocumentRules.parse(form.replace("4.865", invalid))
                    .getJSONObject("fields")
                    .has("accruedInterestPer100"),
                invalid,
            )
        }
        for (denominator in listOf("100.5", "100,000")) {
            assertFalse(
                InvestmentDocumentRules.parse(form.replace("per FRW 100", "per FRW $denominator"))
                    .getJSONObject("fields")
                    .has("accruedInterestPer100"),
                denominator,
            )
        }
        assertFailsWith<DocumentParseException> { InvestmentDocumentRules.parse(form + "\nAI = FRW 4.866 per FRW 100") }
        assertFailsWith<DocumentParseException> {
            InvestmentDocumentRules.parse(form + "\nClean price: 99.5\nClean price: 100")
        }
        assertFalse(
            InvestmentDocumentRules.parse(form + "\nClean price: 0").getJSONObject("fields").has("cleanPricePercent"),
        )
    }
}
