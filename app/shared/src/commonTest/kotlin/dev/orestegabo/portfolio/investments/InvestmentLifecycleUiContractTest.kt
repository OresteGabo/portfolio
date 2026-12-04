package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertIs
import kotlin.test.assertNull

class InvestmentLifecycleUiContractTest {
    @Test
    fun bondFilterRetainsItsLabelsAndKeepsAllOutsideTheDomainLifecycle() {
        assertEquals(listOf("all", "active", "submitted", "sold", "matured"), BondStatus.entries.map { it.value })
        assertEquals(listOf("All", "Active", "Submitted", "Sold", "Matured"), BondStatus.entries.map { it.label })
        assertEquals(BondStatus.entries.map { it.label }, BondStatus.entries.map { it.toString() })
        assertNull(InvestmentStatus.fromWireOrNull(BondStatus.ALL.value))
        assertEquals(
            InvestmentStatus.entries.filter { it != InvestmentStatus.CANCELLED }.map { it.wireValue },
            BondStatus.entries.drop(1).map { it.value },
        )
    }

    @Test
    fun knownLegacyCancellationDoesNotBroadenGuestWriteAdmission() {
        assertEquals(InvestmentStatus.CANCELLED, InvestmentStatus.fromWireOrNull("cancelled"))
        for (status in listOf("submitted", "active", "sold", "matured")) {
            assertEquals(
                status,
                GuestPortfolioSchema.normalizeBond(guestBondFixture().put("status", status)).text("status"),
            )
        }
        for (status in listOf("active", "sold")) {
            assertEquals(
                status,
                GuestPortfolioSchema.normalizeShare(guestShareFixture().put("status", status)).text("status"),
            )
        }
        for (status in listOf("cancelled", "canceled", "unknown", "ACTIVE", "active ")) {
            assertFails { GuestPortfolioSchema.normalizeBond(guestBondFixture().put("status", status)) }
            assertFails { GuestPortfolioSchema.normalizeShare(guestShareFixture().put("status", status)) }
        }
        for (status in listOf("submitted", "matured")) {
            assertFails { GuestPortfolioSchema.normalizeShare(guestShareFixture().put("status", status)) }
        }
    }

    @Test
    fun calendarKeepsLegacyCancellationAndUnknownReadStatesDistinct() {
        val purchase = guestBondFixture()
        val issue =
            JsonRecord()
                .put("isin", purchase.text("isin"))
                .put("settlementDate", purchase.text("settlementDate"))
                .put("maturityDate", purchase.text("maturityDate"))
        val expected =
            mapOf(
                "cancelled" to CalendarPurchaseStatus.NONE,
                "active" to CalendarPurchaseStatus.CONFIRMED,
                "submitted" to CalendarPurchaseStatus.PENDING,
                "unknown" to CalendarPurchaseStatus.RECORDED,
                "ACTIVE" to CalendarPurchaseStatus.RECORDED,
                "canceled" to CalendarPurchaseStatus.RECORDED,
            )
        for ((status, result) in expected) {
            assertEquals(
                result,
                calendarIssuePurchases(
                        issue,
                        listOf(JsonRecord(purchase.toString()).put("status", status)),
                        emptyList(),
                        true,
                    )
                    .status,
                status,
            )
        }
    }

    @Test
    fun duplicateImportKeepsItsOwnCaseFoldingAndLegacyCancellationExceptions() {
        val document = JsonRecord().put("id", "proof")
        val review = JsonRecord().put("kind", "bond")
        for (status in
            listOf(
                "submitted",
                "SUBMITTED",
                "pending",
                "Pending",
                "cancelled",
                "CANCELLED",
                "canceled",
                "Canceled",
                "rejected",
                "REJECTED",
                "",
            )) {
            val row = JsonRecord().put("id", "purchase").put("status", status).put("confirmationDocumentId", "proof")
            assertNull(completedImportPurchase(document, review, listOf(row), null), status)
        }
        // Unlike admission, this recovery read historically accepts unknown nonblank states and does not trim them.
        for (status in listOf("active", "ACTIVE", "sold", "matured", "unknown", " submitted ")) {
            val row = JsonRecord().put("id", "purchase").put("status", status).put("confirmationDocumentId", "proof")
            assertEquals(row, completedImportPurchase(document, review, listOf(row), null), status)
        }
    }

    @Test
    fun historyAdmitsOnlyExactPendingOrdersWithoutDiscardingOpenPurchaseRecords() {
        val selected = JsonRecord().put("ticker", "BOK").put("currency", "RWF")
        val purchase =
            JsonRecord(selected.toString())
                .put("id", "purchase")
                .put("tradeDate", "2026-12-01")
                .put("status", "future-investment-status")
        val statuses = listOf("pending", "executed", "cancelled", "confirmed", "PENDING", "pending ", "unknown", "")
        val orders = statuses.mapIndexed { index, status ->
            JsonRecord(selected.toString())
                .put("id", "order-$index")
                .put("requestDate", "2026-12-02")
                .put("status", status)
        }
        val entries = shareHistoryEntries(listOf(purchase), orders, selected)
        assertEquals(listOf("order:order-0", "purchase:purchase"), entries.map { it.key })
        assertIs<ShareHistoryEntry.PendingOrder>(entries.first())
        assertIs<ShareHistoryEntry.Purchase>(entries.last())
        assertEquals("future-investment-status", entries.last().record.text("status"))
        assertEquals(statuses, orders.map { it.text("status") })
    }
}
