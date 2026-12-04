package dev.orestegabo.portfolio.investments

import kotlin.test.*

class PendingShareImportMatchTest {
    private fun review() =
        JsonRecord()
            .put("kind", "equity")
            .put("missingFields", JsonList())
            .put(
                "fields",
                JsonRecord()
                    .put("securityName", "Synthetic company")
                    .put("ticker", "BOK")
                    .put("currency", "RWF")
                    .put("shares", 1000)
                    .put("pricePerShare", 720)
                    .put("grossConsideration", 720000)
                    .put("totalCharges", 12312)
                    .put("netAmountPayable", 732312)
                    .put("tradeDate", "2026-11-18")
                    .put("contractNote", "TEST-001")
                    .put("broker", "Synthetic broker"),
            )

    private fun order() =
        JsonRecord()
            .put("id", "order")
            .put("status", "pending")
            .put("ticker", "BOK")
            .put("currency", "RWF")
            .put("shares", 1000)
            .put("pricePerShare", 720)
            .put("requestDate", "2026-11-01")

    @Test
    fun offersAnExplicitChoiceWithoutChangingTheContract() {
        val pdf = review()
        val before = pdf.toString()
        assertEquals(1, matchingPendingShareOrders(pdf, listOf(order())).size)
        assertEquals(before, pdf.toString())
        assertFalse(pdf.has("pendingOrderId"))
    }

    @Test
    fun rejectsDifferentSecuritiesQuantitiesCurrenciesFutureRequestsAndNonPendingOrders() {
        for ((key, value) in
            listOf(
                "ticker" to "BLR",
                "shares" to 900,
                "currency" to "USD",
                "requestDate" to "2026-11-19",
                "requestDate" to "",
                "status" to "confirmed",
                "id" to "",
            )) {
            assertTrue(matchingPendingShareOrders(review(), listOf(order().put(key, value))).isEmpty(), "$key=$value")
        }
    }

    @Test
    fun laterExecutionAcrossMonthOrYearBoundariesUsesTheActualContractPrice() {
        val pdf = review()
        val before = pdf.toString()
        for (requestDate in listOf("2026-10-31", "2025-12-31")) {
            val pending = order().put("requestDate", requestDate).put("pricePerShare", 719)
            assertEquals(listOf(pending), matchingPendingShareOrders(pdf, listOf(pending)))
            val actual = pendingShareContractInput(pdf, pending)
            assertEquals(720.0, actual.optDouble("pricePerShare"))
            assertEquals("2026-11-18", actual.text("tradeDate"))
        }
        assertEquals(before, pdf.toString())
    }

    @Test
    fun exactPriceAndMonthAppearFirstButEveryCandidateStillRequiresSelection() {
        val oldSamePrice = order().put("id", "old-price").put("requestDate", "2026-10-31")
        val changedPrice = order().put("id", "changed-price").put("pricePerShare", 719)
        val exact = order().put("id", "exact")
        val tied = order().put("id", "tied")
        val pdf = review()
        assertEquals(
            listOf("exact", "tied", "old-price", "changed-price"),
            matchingPendingShareOrders(pdf, listOf(changedPrice, oldSamePrice, exact, tied)).map { it.text("id") },
        )
        assertFalse(pdf.has("pendingOrderId"))
    }

    @Test
    fun anExplicitSecurityIdentifierCannotDisagreeEvenWhenTheTickerMatches() {
        val pdf = review()
        pdf.put("fields", pdf.getJSONObject("fields").put("isin", "RW000A1JCYA5"))
        val pending = order().put("isin", "RW000A1H63N6")
        assertTrue(matchingPendingShareOrders(pdf, listOf(pending)).isEmpty())
        assertFailsWith<IllegalArgumentException> { pendingShareContractInput(pdf, pending) }
        pending.put("isin", " rw000a1jcya5 ")
        assertEquals(1, matchingPendingShareOrders(pdf, listOf(pending)).size)
        pendingShareContractInput(pdf, pending)
    }

    @Test
    fun directConfirmationRejectsPartialOrOversizedFills() {
        for (pending in
            listOf(
                order().put("shares", 1100),
                order().put("shares", 900),
            )) {
            assertFailsWith<IllegalArgumentException> { pendingShareContractInput(review(), pending) }
        }
        val sameDay = order().put("requestDate", "2026-11-18")
        assertEquals(1, matchingPendingShareOrders(review(), listOf(sameDay)).size)
        pendingShareContractInput(review(), sameDay)
    }

    @Test
    fun anExplicitlyChosenOlderContractCanBeLinkedWithoutBeingSuggestedAutomatically() {
        val pdf = review()
        val before = pdf.toString()
        val pending = order().put("requestDate", "2026-12-01")
        assertTrue(matchingPendingShareOrders(pdf, listOf(pending)).isEmpty())
        assertEquals("2026-11-18", pendingShareContractInput(pdf, pending).text("tradeDate"))
        assertEquals(before, pdf.toString())
    }

    @Test
    fun missingCompanyOrCurrencyCannotEstablishAMatch() {
        for (field in listOf("ticker", "currency")) {
            val pdf = review()
            pdf.put("fields", pdf.getJSONObject("fields").put(field, ""))
            val pending = order().put(field, "")
            assertTrue(matchingPendingShareOrders(pdf, listOf(pending)).isEmpty())
            assertFailsWith<IllegalArgumentException> { pendingShareContractInput(pdf, pending) }
        }
    }

    @Test
    fun returnsAllMatchingOrdersForExplicitChoiceRatherThanPickingOne() {
        assertEquals(
            listOf("first", "second"),
            matchingPendingShareOrders(
                    review(),
                    listOf(order().put("id", "first"), order().put("id", "second")),
                )
                .map { it.text("id") },
        )
    }

    @Test
    fun malformedOrOtherDocumentKindsOfferNoMatches() {
        assertTrue(matchingPendingShareOrders(JsonRecord().put("kind", "equity"), listOf(order())).isEmpty())
        assertTrue(matchingPendingShareOrders(review().put("kind", "bond"), listOf(order())).isEmpty())
        val pdf = review()
        pdf.put("fields", pdf.getJSONObject("fields").put("tradeDate", "invalid"))
        assertTrue(matchingPendingShareOrders(pdf, listOf(order())).isEmpty())
    }
}
