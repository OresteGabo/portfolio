package dev.orestegabo.portfolio.investments

import kotlin.test.*

class BondApplicationDocumentRulesTest {
    private val form="""Markets and Banking Operations Directorate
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
    @Test fun recognizesReopenedAndNewApplicationFormsWithoutCreatingAnAllocation() {
        for(label in listOf("Reopen date","Issuance date")) {
            val review=InvestmentDocumentRules.parse(form.replace("Reopen date",label))
            assertEquals("bond-application",review.text("kind"))
            val fields=review.getJSONObject("fields")
            assertEquals("2026-12-16",fields.text("issuanceDate"));assertEquals("2026-12-18",fields.text("settlementDate"))
            assertEquals("2033-07-08",fields.text("maturityDate"));assertEquals(7,fields.optInt("tenorYears"))
            assertEquals("FXD2/2026/7YR",fields.text("bondName"))
            for(key in listOf("faceValue","amountInvested","couponRate","pricePercent","accruedInterestPaid"))assertFalse(fields.has(key),key)
        }
    }
    @Test fun rejectsIncompleteConflictingOrMixedDocuments() {
        for(input in listOf(form.replace("18/12/2026","31/02/2026"),form.replace("Tenor: 7 years",""),
            form+"\nIssuance date: 17/12/2026",form+"\nEQUITY PURCHASE CONTRACT NOTE",form+"\nINVESTOR RESULTS")) {
            assertFailsWith<DocumentParseException> { InvestmentDocumentRules.parse(input) }
        }
    }
}
