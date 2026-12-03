package dev.orestegabo.portfolio.investments

import kotlin.test.*
import kotlinx.datetime.LocalDate

class InvestmentDetailsTest {
    private val today = LocalDate(2026, 10, 31)

    private fun bond(status: String = "active") =
        JsonRecord(
            """{
        "id":"bond-a","currency":"RWF","status":"$status","purchaseDate":"2026-01-01",
        "maturityDate":"2027-10-31","faceValue":2200000,"couponRate":0.115,
        "withholdingTaxRate":0.05,"couponFrequency":2,
        "couponDates":["2026-10-31","2027-04-30","2027-10-31"]
    }""",
        )

    private fun receipt(method: String, id: String = "bond-a", currency: String = "RWF", received: Boolean = true) =
        JsonRecord()
            .put("purchaseId", id)
            .put("currency", currency)
            .put("dueDate", today.toString())
            .put("received", received)
            .put("method", method)

    @Test
    fun dueTodayRemainsVisibleUntilManuallyConfirmedAndUsesPublishedDates() {
        assertEquals(today, nextDetailCoupon(bond(), emptyList(), today))
        assertEquals(today, nextDetailCoupon(bond(), listOf(receipt("automatic")), today))
        assertEquals(LocalDate(2027, 4, 30), nextDetailCoupon(bond(), listOf(receipt("manual")), today))
        assertEquals(LocalDate(2027, 4, 30), nextDetailCoupon(bond(), emptyList(), LocalDate(2026, 11, 1)))
        assertEquals(126500.0, bond().terms()!!.grossCouponPayment())
        assertEquals(120175.0, bond().terms()!!.netCouponPayment())
    }

    @Test
    fun anotherBondCurrencyOrNegativeReceiptCannotHideTodaysCoupon() {
        for (receipt in
            listOf(
                receipt("manual", id = "bond-b"),
                receipt("manual", currency = "USD"),
                receipt("manual", received = false),
            )) {
            assertEquals(today, nextDetailCoupon(bond(), listOf(receipt), today))
        }
    }

    @Test
    fun pendingSoldMaturedAndInvalidTermsNeverInventANextPayment() {
        for (status in listOf("submitted", "sold", "matured")) assertNull(
            nextDetailCoupon(bond(status), emptyList(), today),
        )
        assertNull(nextDetailCoupon(bond(), emptyList(), LocalDate(2027, 11, 1)))
        assertNull(nextDetailCoupon(bond().put("maturityDate", "invalid"), emptyList(), today))
        assertNull(
            nextDetailCoupon(bond().put("couponFrequency", 7).put("couponDates", JsonList()), emptyList(), today),
        )
    }

    @Test
    fun shareHistoryStaysScopedToTickerAndCurrencyWithNewestTradeFirst() {
        fun lot(id: String, ticker: String, currency: String, date: String) =
            JsonRecord().put("id", id).put("ticker", ticker).put("currency", currency).put("tradeDate", date)
        val selected = lot("a", "IMR", "RWF", "2026-01-01")
        val rows =
            listOf(
                selected,
                lot("b", "IMR", "USD", "2026-10-31"),
                lot("c", "BOK", "RWF", "2026-10-31"),
                lot("d", "IMR", "RWF", "2026-10-30"),
            )
        assertEquals(listOf("d", "a"), shareDetailLots(rows, selected).map { it.text("id") })
    }

    @Test
    fun missingBondAmountsDoNotBecomeZeroIncomeOrATaxExemption() {
        assertNotNull(bondDetailTerms(bond()))
        for (field in listOf("faceValue", "couponRate", "withholdingTaxRate")) {
            assertNull(bondDetailTerms(bond().put(field, null)))
        }
        assertEquals(126500.0, bondDetailTerms(bond().put("withholdingTaxRate", 0))!!.netCouponPayment())
    }

    @Test
    fun quotePresentationKeepsUnavailableFutureForeignAndCachedPricesDistinct() {
        fun quote(price: Double, date: String = today.toString(), stale: Boolean = false) =
            JsonRecord()
                .put("source", JsonRecord().put("publishedAt", date).put("stale", stale))
                .put("quotes", JsonList(listOf(JsonRecord().put("ticker", "IMR").put("closing", price))))
        assertEquals(100.0, detailQuote(quote(100.0), "IMR", "RWF", today).price)
        assertTrue(detailQuote(quote(100.0, stale = true), "IMR", "RWF", today).cached)
        assertEquals(100.0, detailQuote(quote(100.0, stale = true), "IMR", "RWF", today).price)
        assertNull(detailQuote(quote(100.0), "IMR", "USD", today).price)
        assertNull(detailQuote(quote(100.0, "2026-11-01"), "IMR", "RWF", today).price)
        assertNull(detailQuote(quote(0.0), "IMR", "RWF", today).price)
        assertNull(detailQuote(null, "IMR", "RWF", today).price)
    }
}
