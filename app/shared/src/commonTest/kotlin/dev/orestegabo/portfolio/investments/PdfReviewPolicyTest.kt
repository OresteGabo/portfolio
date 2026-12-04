package dev.orestegabo.portfolio.investments

import kotlin.test.*

class PdfReviewPolicyTest {
    @Test
    fun typedKindViewReadsExactWireKindsWithoutChangingTheProposal() {
        for (kind in InvestmentDocumentKind.entries) {
            val review = JsonRecord().put("kind", kind.wireValue).readOnlyCopy()
            val before = review.toString()
            assertEquals(kind, review.documentKind)
            assertEquals(kind.wireValue, review.text("kind"))
            assertEquals(before, review.toString())
        }
        for (raw in listOf("", "unknown", "BOND", " equity ")) {
            assertNull(JsonRecord().put("kind", raw).documentKind)
        }
        assertNull(JsonRecord().documentKind)
    }

    @Test
    fun purchaseContextPreservesAllDocumentKindsAndUnknownKindFallback() {
        for (kind in
            listOf(
                "bond",
                "equity",
                "statement",
                "bond-issuance",
                "bond-application",
                "unknown",
                "",
                "BOND",
                " bond ",
            )) {
            val review = JsonRecord().put("kind", kind).readOnlyCopy()
            validatePurchasePdfReview(review, false, null)
            if (kind in listOf("bond", "statement", "bond-issuance")) validatePurchasePdfReview(review, true, null)
            else
                assertEquals(
                    "Use a BNR bond confirmation PDF.",
                    assertFailsWith<IllegalArgumentException> {
                            validatePurchasePdfReview(review, true, null)
                        }
                        .message,
                )
        }
    }

    @Test
    fun statementReviewBypassesPurchaseTargetWhilePublicIssuanceRequiresABondTarget() {
        for (targetKind in listOf("bond", "equity", "unknown")) {
            val target = JsonRecord().put("kind", targetKind)
            validatePurchasePdfReview(JsonRecord().put("kind", "statement"), true, target)
            val issuance = JsonRecord().put("kind", "bond-issuance")
            if (targetKind == "bond") validatePurchasePdfReview(issuance, true, target)
            else
                assertEquals(
                    "This PDF does not match the statement purchase. Choose its confirmation document.",
                    assertFailsWith<IllegalArgumentException> { validatePurchasePdfReview(issuance, true, target) }
                        .message,
                )
        }
    }

    @Test
    fun purchaseTargetStillChecksTheExistingContractFinancialAndIdentityRules() {
        val fields =
            JsonRecord()
                .put("currency", "RWF")
                .put("broker", "BK Capital")
                .put("contractNote", "note")
                .put("ticker", "BOK")
                .put("tradeDate", "2026-11-01")
                .put("shares", 100)
                .put("pricePerShare", 720)
                .put("netAmountPayable", 73231.2)
        val review =
            JsonRecord().put("kind", "equity").put("fields", fields).put("missingFields", JsonList()).readOnlyCopy()
        val target =
            JsonRecord()
                .put("kind", "equity")
                .put("contractNote", "note")
                .put("ticker", "BOK")
                .put("date", "2026-11-01")
                .put("shares", 100)
                .put("pricePerShare", 720)
                .put("amount", 73231.2)
        val original = review.toString()
        validatePurchasePdfReview(review, false, target)
        for ((key, value) in listOf("ticker" to "OTHER", "contractNote" to "different", "date" to "2026-11-02")) {
            assertFailsWith<IllegalArgumentException> {
                validatePurchasePdfReview(review, false, JsonRecord(target.toString()).put(key, value))
            }
        }
        for (key in listOf("shares", "pricePerShare", "amount")) assertFailsWith<IllegalArgumentException> {
            validatePurchasePdfReview(review, false, JsonRecord(target.toString()).put(key, 1))
        }
        assertEquals(original, review.toString())
    }

    @Test
    fun guestAdmissionAcceptsIncompletePersonalReviewsWithoutAuthorizingASave() {
        for (kind in listOf("bond", "equity")) {
            val review =
                JsonRecord()
                    .put("kind", kind)
                    .put("fields", JsonRecord())
                    .put("missingFields", JsonList(listOf("amount")))
                    .readOnlyCopy()
            validateGuestPdfReview(review)
            assertFailsWith<IllegalArgumentException> { importedPurchaseInput(review) }
        }
    }

    @Test
    fun guestAdmissionRejectsOtherKindsAndMissingFieldsInTheSameOrder() {
        for (kind in listOf("statement", "bond-issuance", "bond-application", "unknown", "", "BOND", " equity ")) {
            assertEquals(
                "unsupported",
                assertFailsWith<IllegalArgumentException> {
                        validateGuestPdfReview(JsonRecord().put("kind", kind))
                    }
                    .message,
            )
        }
        for (kind in listOf("bond", "equity")) {
            assertEquals(
                "missing review fields",
                assertFailsWith<IllegalArgumentException> {
                        validateGuestPdfReview(JsonRecord().put("kind", kind))
                    }
                    .message,
            )
        }
    }

    @Test
    fun missingAndDifferentlyCasedKindsDoNotBecomePersonalPurchaseKinds() {
        val reviews =
            listOf(
                JsonRecord(),
                JsonRecord().put("kind", "EQUITY"),
                JsonRecord().put("kind", " equity "),
                JsonRecord().put("kind", "unsupported"),
            )
        for (review in reviews) {
            val before = review.toString()
            validatePurchasePdfReview(review, false, null)
            assertFailsWith<IllegalArgumentException> { validatePurchasePdfReview(review, true, null) }
            assertEquals(
                "unsupported",
                assertFailsWith<IllegalArgumentException> { validateGuestPdfReview(review) }.message,
            )
            val saved =
                JsonRecord()
                    .put("kind", review.text("kind"))
                    .put("status", "active")
                    .put("confirmationDocumentId", "doc")
                    .put("contractDocumentId", "doc")
            assertNull(completedImportPurchase(JsonRecord().put("id", "doc"), review, listOf(saved), null))
            assertEquals(before, review.toString())
        }
    }

    @Test
    fun bondOnlyRejectionPrecedesStatementMismatchAndLeavesInputsUnchanged() {
        val review = JsonRecord().put("kind", "equity").readOnlyCopy()
        val target = JsonRecord().put("kind", "bond").readOnlyCopy()
        val before = listOf(review.toString(), target.toString())

        val failure =
            assertFailsWith<IllegalArgumentException> {
                validatePurchasePdfReview(review, true, target)
            }

        assertEquals("Use a BNR bond confirmation PDF.", failure.message)
        assertEquals(before, listOf(review.toString(), target.toString()))
    }
}
