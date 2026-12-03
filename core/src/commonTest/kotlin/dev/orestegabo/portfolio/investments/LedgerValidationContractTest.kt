package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject

/** Synthetic values protect the ledger's wire shape, validation order and lot-specific policy. */
class LedgerValidationContractTest {
    private val today = LocalDate(2026, 12, 3)

    private fun holding(status: String = "active") =
        JsonRecord()
            .put("id", "purchase")
            .put("status", status)
            .put("ticker", "TEST")
            .put("currency", "RWF")
            .put("tradeDate", "2026-12-01")
            .put("shares", 3)
            .put("netAmountPayable", 10.0)

    private fun transaction(kind: String = "deposit") =
        JsonRecord()
            .put("kind", kind)
            .put("date", today.toString())
            .put("currency", "RWF")
            .put("note", "  synthetic note  ")
            .put("amount", 12.5)

    private fun sale() = transaction("sale").put("holdingId", "purchase").put("shares", 1).put("price", 5)

    @Test
    fun normalizedCashAndSaleFieldsKeepTheirOrderAndDoNotMutateInputs() {
        val cash = transaction().put("holdingId", "ignored").put("realizedGain", 999)
        val cashBefore = cash.toString()
        val normalized = validateLedgerEntry(cash, emptyList(), emptyList(), today)
        assertEquals(listOf("kind", "date", "currency", "note", "amount"), normalized.element().keys.toList())
        assertEquals("synthetic note", normalized.text("note"))
        assertEquals(cashBefore, cash.toString())

        val purchase = holding()
        val original = purchase.toString()
        val input = sale()
        val inputBefore = input.toString()
        val result = validateLedgerEntry(input, listOf(purchase), emptyList(), today)
        assertEquals(
            listOf(
                "kind",
                "date",
                "currency",
                "note",
                "holdingId",
                "ticker",
                "shares",
                "price",
                "fees",
                "tax",
                "amount",
                "allocatedCost",
                "realizedGain",
            ),
            result.element().keys.toList(),
        )
        assertEquals(0.0, result.getDouble("fees"))
        assertEquals(0.0, result.getDouble("tax"))
        assertEquals(5.0, result.getDouble("amount"))
        assertEquals(3.33, result.getDouble("allocatedCost"))
        assertEquals(1.67, result.getDouble("realizedGain"))
        assertEquals(original, purchase.toString())
        assertEquals(inputBefore, input.toString())
    }

    @Test
    fun envelopeValidationKeepsItsExistingErrorPrecedence() {
        val input =
            sale().put("kind", "unknown").put("date", "not-a-date").put("currency", "rwf").put("note", "x".repeat(501))
        fun message(): String? =
            assertFailsWith<IllegalArgumentException> {
                    validateLedgerEntry(input, emptyList(), emptyList(), today)
                }
                .message

        assertEquals("Choose a transaction type.", message())
        input.put("kind", "sale")
        assertEquals("Enter a valid transaction date.", message())
        input.put("date", "2026-12-04")
        assertEquals("Transactions cannot be dated in the future.", message())
        input.put("date", today.toString())
        assertEquals("Choose a three-letter currency.", message())
        input.put("currency", "RWF")
        assertEquals("Keep the note under 500 characters.", message())
    }

    @Test
    fun holdingSelectionRequiresExactlyOnePurchaseAndPrecedesSaleNumbers() {
        val invalidQuantity = sale().put("shares", 0)
        for (holdings in listOf(emptyList(), listOf(holding(), holding()))) {
            val failure =
                assertFailsWith<IllegalStateException> {
                    validateLedgerEntry(invalidQuantity, holdings, emptyList(), today)
                }
            assertEquals("Choose a saved share purchase.", failure.message)
        }
        val inactiveFailure =
            assertFailsWith<IllegalArgumentException> {
                validateLedgerEntry(invalidQuantity, listOf(holding("submitted")), emptyList(), today)
            }
        assertEquals("Only an active share purchase can be sold.", inactiveFailure.message)
    }

    @Test
    fun dividendsUsePurchaseIdentityWithoutApplyingSaleSpecificStatusOrQuantityRules() {
        val dividend = transaction("dividend").put("holdingId", "purchase").put("shares", -999).put("ticker", "FORGED")
        val result = validateLedgerEntry(dividend, listOf(holding("submitted")), emptyList(), today)
        assertEquals("TEST", result.text("ticker"))
        assertEquals(12.5, result.getDouble("amount"))
        assertFalse(result.has("shares"))
        assertFalse(result.has("allocatedCost"))
        assertEquals(
            listOf("kind", "date", "currency", "note", "holdingId", "ticker", "amount"),
            result.element().keys.toList(),
        )
    }

    @Test
    fun purchaseDateAndTodayAreInclusiveWhileEarlierAndFutureDatesAreRejected() {
        for (date in listOf("2026-12-01", "2026-12-03")) {
            assertEquals(
                date,
                validateLedgerEntry(sale().put("date", date), listOf(holding()), emptyList(), today).text("date"),
            )
        }
        for (date in listOf("2026-11-30", "2026-12-04")) {
            assertFailsWith<IllegalArgumentException>(date) {
                validateLedgerEntry(sale().put("date", date), listOf(holding()), emptyList(), today)
            }
        }
    }

    @Test
    fun fullDisposalConsumesThePriorRoundedCostRemainder() {
        val prior =
            listOf(
                JsonRecord()
                    .put("kind", "sale")
                    .put("holdingId", "purchase")
                    .put("shares", 1)
                    .put("allocatedCost", 3.33),
                JsonRecord().put("kind", "sale").put("holdingId", "other").put("shares", 100).put("allocatedCost", 999),
                JsonRecord()
                    .put("kind", "dividend")
                    .put("holdingId", "purchase")
                    .put("shares", 100)
                    .put("allocatedCost", 999),
            )
        val finalSale = validateLedgerEntry(sale().put("shares", 2), listOf(holding()), prior, today)
        assertEquals(6.67, finalSale.getDouble("allocatedCost"))
        assertEquals(3.33, finalSale.getDouble("realizedGain"))
    }

    @Test
    fun missingPurchaseCostKeepsDistinctBalanceAndSaleAdmissionPolicies() {
        val noCost = JsonRecord(JsonObject(holding().element().filterKeys { it != "netAmountPayable" }))
        assertEquals(0.0, shareBalances(listOf(noCost), emptyList()).single().getDouble("remainingCost"))
        assertFailsWith<IllegalArgumentException> {
            validateLedgerEntry(sale(), listOf(noCost), emptyList(), today)
        }
    }

    @Test
    fun emptyCashAndCurrencyOrderingRemainStable() {
        assertEquals(emptyList(), recordedCash(PortfolioSnapshot(), emptyList(), emptyList(), today))
        val entries =
            listOf(
                transaction().put("currency", "USD").put("amount", 2),
                transaction().put("currency", "RWF").put("amount", 3),
                transaction("withdrawal").put("currency", "USD").put("amount", 0.5),
            )
        assertEquals(
            listOf(RecordedCash("RWF", 3.0, 0.0, 0.0), RecordedCash("USD", 1.5, 0.0, 0.0)),
            recordedCash(PortfolioSnapshot(), emptyList(), entries, today),
        )
    }
}
