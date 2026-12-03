package dev.orestegabo.portfolio.investments

import kotlin.test.*
import kotlinx.datetime.LocalDate

class BondSettlementEstimateTest {
    private fun purchase(status: String = "submitted") =
        JsonRecord()
            .put("status", status)
            .put("instrumentType", "treasury")
            .put("issuer", "Government of Rwanda")
            .put("market", "primary")
            .put("currency", "RWF")
            .put("faceValue", 1_000_000)
            .put("pricePercent", 99.5)
            .put("accruedInterestPaid", 125.25)
            .put("feesPaid", 11_000)
            .put("settlementDate", "2026-12-18")
            .put("maturityDate", "2033-07-08")
            .put("purchaseDate", "2026-12-01")
            .put("couponRate", .12)
            .put("withholdingTaxRate", .05)

    @Test
    fun existingRecordedCostAndCouponsUseSeparateAmounts() {
        for (status in listOf("submitted", "active")) {
            val row = purchase(status)
            assertEquals(1_006_125.25, row.bondCashCost())
            assertEquals(114_000.0, row.netAnnualBondCoupon())
        }
        val summary = PortfolioSnapshot(purchases = listOf(purchase("active"))).summary(LocalDate(2026, 12, 1)).single()
        assertEquals(1_000_000.0, summary.bondFaceValue)
        assertEquals(1_006_125.25, summary.bondCashCost)
    }

    private fun terms(quote: Double? = 4.865, clean: Double? = null) =
        JsonRecord().put("settlementDate", "2026-12-18").also {
            if (quote != null) it.put("accruedInterestPer100", quote)
            if (clean != null) it.put("cleanPricePercent", clean)
        }

    @Test
    fun quotedInterestAddsToEstimatedCashWithoutChangingPrincipalOrCoupon() {
        val estimate = assertNotNull(bondSettlementEstimate(1_000_000.0, terms(), "public-form", fees = 11_000.0))
        assertEquals(48_650.0, estimate.getDouble("accruedInterest"))
        assertEquals(1_000_000.0, estimate.getDouble("cleanConsideration"))
        assertEquals(1_059_650.0, estimate.getDouble("cashCost"))
        assertTrue(estimate.optBoolean("cleanPriceEstimated"))
        val row = purchase().put("accruedInterestPaid", 0).put("pricePercent", 100).put("settlementEstimate", estimate)
        assertEquals(1_059_650.0, row.bondCashCost())
        assertEquals(1_000_000.0, row.getDouble("faceValue"))
        assertEquals(114_000.0, row.netAnnualBondCoupon())
        assertEquals(
            1_000_000.0,
            PortfolioSnapshot(purchases = listOf(row)).summary(LocalDate(2026, 12, 1)).single().bondFaceValue,
        )
    }

    @Test
    fun knownPricesOverrideAssumptionsAndPositivePaidInterestIsUsedOnce() {
        val estimate =
            assertNotNull(
                bondSettlementEstimate(
                    1_000_000.0,
                    terms(clean = 99.5),
                    "form",
                    fees = 11_000.0,
                    paidAccruedInterest = 125.25,
                ),
            )
        assertEquals(995_000.0, estimate.getDouble("cleanConsideration"))
        assertEquals(125.25, estimate.getDouble("accruedInterest"))
        assertEquals(1_006_125.25, estimate.getDouble("cashCost"))
        assertFalse(estimate.optBoolean("cleanPriceEstimated"))
        val auction =
            assertNotNull(
                bondSettlementEstimate(
                    1_000_000.0,
                    terms(clean = 99.5),
                    "form",
                    pricePercent = 98.75,
                    priceConfirmed = true,
                ),
            )
        assertEquals(987_500.0, auction.getDouble("cleanConsideration"))
        assertFalse(auction.optBoolean("cleanPriceEstimated"))
        assertEquals(
            125.25,
            assertNotNull(
                    bondSettlementEstimate(
                        1_000_000.0,
                        terms(quote = null),
                        "form",
                        paidAccruedInterest = 125.25,
                    ),
                )
                .getDouble("accruedInterest"),
        )
    }

    @Test
    fun componentsRoundAtTheMoneyBoundaryButQuotePrecisionIsRetained() {
        val estimate =
            assertNotNull(bondSettlementEstimate(100_000.0, terms(quote = .000005, clean = 99.123455), "form"))
        assertEquals(.000005, estimate.getDouble("accruedInterestPer100"))
        assertEquals(.01, estimate.getDouble("accruedInterest"))
        assertEquals(99_123.46, estimate.getDouble("cleanConsideration"))
        assertEquals(99_123.47, estimate.getDouble("cashCost"))
    }

    @Test
    fun explicitZeroIsKnownButMissingInterestDoesNotBecomeAZeroTotal() {
        val zero = assertNotNull(bondSettlementEstimate(100_000.0, terms(quote = 0.0), "form"))
        assertEquals(0.0, zero.getDouble("accruedInterest"))
        assertEquals(100_000.0, zero.getDouble("cashCost"))
        assertNull(bondSettlementEstimate(100_000.0, terms(quote = null), "form"))
        val partial = assertNotNull(bondSettlementEstimate(100_000.0, terms(quote = null, clean = 99.5), "form"))
        assertEquals(99_500.0, partial.getDouble("cleanConsideration"))
        assertFalse(partial.has("accruedInterest"))
        assertFalse(partial.has("cashCost"))
    }

    @Test
    fun invalidInputsNeverProduceAnEstimate() {
        for (face in listOf(0.0, -100_000.0, 100_001.0, Double.NaN, Double.POSITIVE_INFINITY, 1e14)) assertNull(
            bondSettlementEstimate(face, terms(), "form"),
        )
        for (bad in listOf(-.1, 100.01, .0000001)) assertNull(
            bondSettlementEstimate(100_000.0, terms(quote = bad), "form"),
        )
        assertNull(bondSettlementEstimate(100_000.0, terms().put("settlementDate", "2026-02-31"), "form"))
        assertNull(bondSettlementEstimate(100_000.0, terms(), "../form"))
        assertNull(bondSettlementEstimate(100_000.0, terms().put("currency", "USD"), "form"))
        assertNull(bondSettlementEstimate(100_000.0, terms(), "form", fees = -1.0))
        assertNull(bondSettlementEstimate(100_000.0, terms(), "form", paidAccruedInterest = -1.0))
    }

    @Test
    fun confirmedOrStaleOrInconsistentCachedEstimatesCannotChangeRecordedCost() {
        val estimate = assertNotNull(bondSettlementEstimate(1_000_000.0, terms(), "public-form", fees = 11_000.0))
        val row = purchase().put("accruedInterestPaid", 0).put("pricePercent", 100).put("settlementEstimate", estimate)
        assertNotNull(row.validBondSettlementEstimate())
        for ((key, value) in
            listOf(
                "status" to "active",
                "settlementDate" to "2026-12-19",
                "currency" to "USD",
                "faceValue" to 2_000_000,
                "pricePercent" to 99.5,
                "feesPaid" to 500,
                "accruedInterestPaid" to 12,
                "applicationFormDocumentId" to "another-form",
            )) {
            val changed = JsonRecord(row.toString()).put(key, value)
            assertNull(changed.validBondSettlementEstimate(), key)
        }
        val active = JsonRecord(row.toString()).put("status", "active")
        assertEquals(1_011_000.0, active.bondCashCost())
        for ((key, value) in
            listOf(
                "cashCost" to 1,
                "accruedInterest" to 1,
                "cleanConsideration" to 1,
                "accruedInterestPer100" to "unreadable",
                "cleanPriceEstimated" to "unknown",
            )) {
            val wrong = JsonRecord(estimate.toString()).put(key, value)
            assertNull(JsonRecord(row.toString()).put("settlementEstimate", wrong).validBondSettlementEstimate(), key)
        }
        val partial =
            assertNotNull(bondSettlementEstimate(1_000_000.0, terms(quote = null, clean = 99.5), "public-form"))
        assertNull(JsonRecord(row.toString()).put("settlementEstimate", partial).validBondSettlementEstimate())
    }

    @Test
    fun pendingCostInsightComponentsReconcileWithEstimatedCashWhileConfirmedCostsStayRecorded() {
        val estimate =
            assertNotNull(bondSettlementEstimate(1_000_000.0, terms(clean = 99.375), "public-form", fees = 11_000.0))
        val row = purchase().put("accruedInterestPaid", 0).put("pricePercent", 100).put("settlementEstimate", estimate)
        val projected =
            PortfolioSnapshot(purchases = listOf(row)).purchaseFeeAnalysis(LocalDate(2026, 12, 1)).currencies.single()
        assertEquals(993_750.0, projected.consideration)
        assertEquals(48_650.0, projected.accruedInterest)
        assertEquals(11_000.0, projected.fees)
        assertEquals(1_053_400.0, projected.cashCost)
        assertEquals(
            projected.cashCost,
            sumMoney(listOf(projected.consideration, projected.accruedInterest, projected.fees)),
        )
        val confirmed =
            PortfolioSnapshot(purchases = listOf(JsonRecord(row.toString()).put("status", "active")))
                .purchaseFeeAnalysis(LocalDate(2026, 12, 1))
                .currencies
                .single()
        assertEquals(1_000_000.0, confirmed.consideration)
        assertEquals(0.0, confirmed.accruedInterest)
        assertEquals(1_011_000.0, confirmed.cashCost)
    }
}
