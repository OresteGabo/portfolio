package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class InvestmentLifecycleContractTest {
    @Test
    fun ledgerKindsRetainTheirDistinctWireValuesAndPurchaseRequirements() {
        val expected = listOf("deposit", "withdrawal", "dividend", "sale")
        assertEquals(expected, CashLedgerKind.entries.map { it.wireValue })
        for (kind in CashLedgerKind.entries) {
            assertEquals(kind, CashLedgerKind.fromWireOrNull(kind.wireValue))
        }
        assertFalse(CashLedgerKind.DEPOSIT.requiresSharePurchase)
        assertFalse(CashLedgerKind.WITHDRAWAL.requiresSharePurchase)
        assertTrue(CashLedgerKind.DIVIDEND.requiresSharePurchase)
        assertTrue(CashLedgerKind.SALE.requiresSharePurchase)
    }

    @Test
    fun investmentAndOrderLifecyclesKeepTheirExistingDistinctProtocols() {
        assertEquals(
            listOf("active", "submitted", "sold", "matured", "cancelled"),
            InvestmentStatus.entries.map { it.wireValue },
        )
        assertEquals(listOf("pending", "executed", "cancelled"), ShareOrderStatus.entries.map { it.wireValue })
        for (status in InvestmentStatus.entries) {
            assertEquals(status, InvestmentStatus.fromWireOrNull(status.wireValue))
        }
        for (status in ShareOrderStatus.entries) {
            assertEquals(status, ShareOrderStatus.fromWireOrNull(status.wireValue))
        }
        assertNull(InvestmentStatus.fromWireOrNull("all"))
        assertNull(InvestmentStatus.fromWireOrNull("pending"))
        assertNull(ShareOrderStatus.fromWireOrNull("submitted"))
        assertNull(ShareOrderStatus.fromWireOrNull("canceled"))
    }

    @Test
    fun wireAdmissionDoesNotTrimChangeCaseOrInventDefaults() {
        for (value in listOf(null, "", "unknown", "DEPOSIT", " deposit", "deposit ", "sale-extra", "coupon")) {
            assertNull(CashLedgerKind.fromWireOrNull(value), value)
        }
        for (value in listOf(null, "", "unknown", "ACTIVE", " active", "active ", "all", "canceled")) {
            assertNull(InvestmentStatus.fromWireOrNull(value), value)
        }
        for (value in listOf(null, "", "unknown", "PENDING", " pending", "pending ", "rejected")) {
            assertNull(ShareOrderStatus.fromWireOrNull(value), value)
        }
    }

    @Test
    fun openReadRecordsKeepTheirLegacyPoliciesWithoutCoercingUnknownKindsOrStatuses() {
        val unknown =
            JsonRecord()
                .put("id", "future-lot")
                .put("status", "future-status")
                .put("shares", 100)
                .put("netAmountPayable", 1000)
        val futureEntry =
            JsonRecord()
                .put("kind", "future-kind")
                .put("holdingId", "future-lot")
                .put("shares", 99)
                .put("allocatedCost", 900)
                .put("amount", 12.5)
                .put("date", "2026-12-03")
                .put("currency", "RWF")
        val balance = shareBalances(listOf(unknown), listOf(futureEntry)).single()
        assertEquals("future-status", balance.text("status"))
        assertEquals(100.0, balance.getDouble("remainingShares"))
        assertEquals(1000.0, balance.getDouble("remainingCost"))
        // Existing cash snapshots count non-withdrawal amounts without interpreting the kind.
        // Closed admission for new writes must not silently filter older/open records on reads.
        val cash = recordedCash(PortfolioSnapshot(), emptyList(), listOf(futureEntry), LocalDate(2026, 12, 3)).single()
        assertEquals(12.5, cash.balance)
        assertEquals(0.0, cash.dividends)
        assertEquals(0.0, cash.realizedGain)
        assertEquals("future-kind", futureEntry.text("kind"))
    }

    @Test
    fun typedLedgerAdmissionKeepsAllFourExistingTransactionsAndRejectsUnknownKindsFirst() {
        val today = LocalDate(2026, 12, 3)
        val holding =
            JsonRecord()
                .put("id", "lot")
                .put("status", "active")
                .put("ticker", "TEST")
                .put("currency", "RWF")
                .put("tradeDate", "2026-01-01")
                .put("shares", 100)
                .put("netAmountPayable", 1000)
        for (wire in listOf("deposit", "withdrawal", "dividend", "sale")) {
            val raw =
                JsonRecord()
                    .put("kind", wire)
                    .put("date", today.toString())
                    .put("currency", "RWF")
                    .put("holdingId", "lot")
                    .put("amount", 12.5)
                    .put("shares", 1)
                    .put("price", 100)
                    .put("fees", 0)
                    .put("tax", 0)
            val before = raw.toString()
            val admitted = validateLedgerEntry(raw, listOf(holding), emptyList(), today)
            assertEquals(wire, admitted.text("kind"))
            assertEquals(CashLedgerKind.fromWireOrNull(wire), CashLedgerKind.fromWireOrNull(admitted.text("kind")))
            assertEquals(before, raw.toString())
        }
        for (wire in listOf("", "SALE", "sale ", "coupon", "future-kind")) {
            val failure =
                assertFailsWith<IllegalArgumentException> {
                    validateLedgerEntry(
                        JsonRecord().put("kind", wire).put("date", "invalid"),
                        emptyList(),
                        emptyList(),
                        today,
                    )
                }
            assertEquals("Choose a transaction type.", failure.message)
        }
    }
}
