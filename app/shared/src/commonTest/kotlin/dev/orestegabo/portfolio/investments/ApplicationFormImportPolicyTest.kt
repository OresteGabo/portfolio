package dev.orestegabo.portfolio.investments

import kotlin.test.*

class ApplicationFormImportPolicyTest {
    private fun review() =
        JsonRecord()
            .put("kind", "bond-application")
            .put(
                "fields",
                JsonRecord()
                    .put("issuanceDate", "2026-12-16")
                    .put("settlementDate", "2026-12-18")
                    .put("maturityDate", "2033-07-08")
                    .put("tenorYears", 7),
            )

    private fun issue() =
        JsonRecord()
            .put("id", "dec-7y")
            .put("closingBookDate", "2026-12-16")
            .put("settlementDate", "2026-12-18")
            .put("maturityDate", "2033-07-08")
            .put("tenorYears", 7)

    @Test
    fun requiresOneExactCalendarMatchAndNeverConfirmsAPendingPurchase() {
        val parsed = review()
        val calendar = issue()
        assertSame(calendar, applicationFormIssue(parsed, listOf(calendar)))
        assertNull(applicationFormIssue(parsed, listOf(calendar, issue())))
        for (key in listOf("settlementDate", "maturityDate", "closingBookDate", "tenorYears")) {
            val wrong = issue().put(key, if (key == "tenorYears") 8 else "2026-12-17")
            assertNull(applicationFormIssue(parsed, listOf(wrong)))
        }
        validatePurchasePdfReview(parsed, false, null)
        assertFailsWith<IllegalArgumentException> { validatePurchasePdfReview(parsed, true, null) }
        assertFailsWith<IllegalArgumentException> { validateGuestPdfReview(parsed) }
    }
}
