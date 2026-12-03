package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Synthetic layouts protect parsing order and proposals independently of native PDF extraction. */
class BondStatementParsingContractTest {
    private val bond =
        """
        GOVERNMENT OF RWANDA
        ISSUANCE NUMBER FXD1/2026/2YR
        BOND CODE RWTEST123456
        TENOR 2 Years
        PRICE 100
        Coupon rate 10 %
        COUPON PAYMENT DATES 01-Jul-26 01-Jan-27 01-Jul-27 01-Jan-28
        SETTLEMENT DATE 01-Jan-2026
        MATURITY DATE 01-Jan-2028
        INVESTOR RESULTS
        Allocation Coupon Amount
        100 1000 1000 50
        BK CAPITAL
    """
            .trimIndent()

    private val statement =
        """
        BK CAPITAL
        CLIENT STATEMENT
        From Date : 01-Jan-2026
        To Date : 31-Jan-2026
        Balance (RWF)
        Opening Balance As On 01-01-2026 0.00 0.00
        02-Jan-2026 Receipt FUNDING 0.00 200.00
        03-Jan-2026 Journal Custody Fee 1.00 0.00
        04-Jan-2026 Purchase 123#01 Purchase of TEST 1 @ 100.00 on 04-01-2026
        1 100.00 101.71 0.00
        05-Jan-2026 Journal Coupon 0.00 5.00
        06-Jan-2026 Journal Empty 0.00 0.00
        07-Jan-2026 Journal January Bond Cost 50.00 0.00
        Closing Balance As On 31-01-2026
    """
            .trimIndent()

    private fun warnings(review: JsonRecord): List<String> = review.getJSONArray("warnings").strings()

    private fun JsonList.strings(): List<String> = (0 until length()).map(::getString)

    @Test
    fun investorAllocationAndScheduleKeepFieldOrderAndExplicitDates() {
        val result = InvestmentDocumentRules.parseBond(bond)
        val fields = result.getJSONObject("fields")
        assertEquals(1000.0, fields.getDouble("faceValue"))
        assertEquals("BK Capital", fields.text("broker"))
        assertEquals("2026-01-01", fields.text("purchaseDate"))
        assertEquals(0.1, fields.getDouble("couponRate"))
        assertEquals(
            listOf("2026-07-01", "2027-01-01", "2027-07-01", "2028-01-01"),
            fields.getJSONArray("couponDates").strings(),
        )
        assertEquals("confirmed", fields.text("scheduleConfidence"))
        assertEquals(emptyList(), result.getJSONArray("missingFields").strings())
        assertEquals(
            listOf(
                "bondName",
                "isin",
                "issuer",
                "instrumentType",
                "currency",
                "market",
                "tenorYears",
                "pricePercent",
                "couponRate",
                "settlementDate",
                "purchaseDate",
                "maturityDate",
                "faceValue",
                "broker",
                "couponDates",
                "firstCouponDate",
                "couponFrequency",
                "scheduleConfidence",
            ),
            fields.element().keys.toList(),
        )
        assertEquals(1, warnings(result).size)
        assertEquals(listOf("parser", "fields", "warnings", "missingFields", "usedOcr"), result.element().keys.toList())
    }

    @Test
    fun ocrAndInvalidCouponDatesKeepConfidenceAndWarningPrecedence() {
        val dates = "01-Jan-26 01-Jul-26 01-Jul-26 31-Feb-27 01-Jan-28 01-Jul-28"
        val result =
            InvestmentDocumentRules.parseBond(
                bond.replace("01-Jul-26 01-Jan-27 01-Jul-27 01-Jan-28", dates),
                usedOcr = true,
            )
        val fields = result.getJSONObject("fields")
        assertEquals(listOf("2026-07-01", "2028-01-01"), fields.getJSONArray("couponDates").strings())
        assertEquals("estimated", fields.text("scheduleConfidence"))
        val messages = warnings(result)
        assertEquals(4, messages.size)
        assertEquals(true, messages[0].startsWith("Trade date defaults"))
        assertEquals(true, messages[1].startsWith("Found 2 coupon dates"))
        assertEquals(true, messages[2].startsWith("Some coupon dates were invalid"))
        assertEquals(true, messages[3].startsWith("This PDF needed text recognition"))
    }

    @Test
    fun ambiguousAllocationsNeverUseAuctionTotalsAsPersonalPrincipal() {
        for (allocation in listOf("100 1000 1000 50 999", "100 - 1000 1000 50", "100 unreadable 1000 50")) {
            val result = InvestmentDocumentRules.parseBond(bond.replace("100 1000 1000 50", allocation))
            assertFalse(result.getJSONObject("fields").has("faceValue"), allocation)
            assertEquals("BK Capital", result.getJSONObject("fields").text("broker"))
            assertEquals(listOf("Your allocated principal"), result.getJSONArray("missingFields").strings())
            assertEquals(true, warnings(result).last().startsWith("Could not identify one investor allocation"))
        }
    }

    @Test
    fun bondDateRepairKeepsItsExistingOcrAndBoundedYearRules() {
        val result =
            InvestmentDocumentRules.parseBond(
                bond.replace("01-Jan-2026", "Ol/Ol/2026").replace("01-Jan-2028", "01/01/2028"),
            )
        // Numeric date admission does not repair OCR characters; month-name dates do.
        assertFalse(result.getJSONObject("fields").has("settlementDate"))
        val repaired = InvestmentDocumentRules.parseBond(bond.replace("01-Jan-2026", "Ol-Jan-2O26"))
        assertEquals("2026-01-01", repaired.getJSONObject("fields").text("settlementDate"))
        assertFalse(
            InvestmentDocumentRules.parseBond(bond.replace("01-Jan-2026", "01-Jan-1999"))
                .getJSONObject("fields")
                .has("settlementDate"),
        )
    }

    @Test
    fun publicIssuanceKeepsSummaryValuesAndNeverPublishesPersonalAllocationFields() {
        val summary =
            bond.substringBefore("INVESTOR RESULTS") +
                """
            SUMMARY MARKET RESULTS
            15-12-2025 RWTEST123456 10,000,000 11,000,000 9,000,000 10 10.0% 10.0%
            Yield rate 10 %
        """
                    .trimIndent()
        val result = assertNotNull(InvestmentDocumentRules.parseIssuance(summary))
        val fields = result.getJSONObject("fields")
        assertEquals("2025-12-15", fields.text("issuanceDate"))
        assertEquals(10_000_000.0, fields.getDouble("amountOffered"))
        assertEquals(11_000_000.0, fields.getDouble("appliedAmount"))
        assertEquals(9_000_000.0, fields.getDouble("amountSold"))
        assertEquals(10.0, fields.getDouble("bidCount"))
        assertEquals(0.1, fields.getDouble("yieldRate"))
        for (field in listOf("purchaseDate", "faceValue", "broker")) assertFalse(fields.has(field), field)
        assertEquals(emptyList(), warnings(result))
        assertEquals(emptyList(), result.getJSONArray("missingFields").strings())
        assertNull(InvestmentDocumentRules.parseIssuance(bond))
    }

    @Test
    fun statementRowsAndMovementsKeepIndependentKindsAndSourceRowNumbers() {
        val result = assertNotNull(InvestmentDocumentRules.parseStatement(statement))
        val rows = result.rows("rows")
        val movements = result.rows("movements")
        assertEquals(listOf("equity", "bond"), rows.map { it.text("kind") })
        assertEquals(listOf(3, 6), rows.map { it.optInt("rowNumber") })
        assertEquals("123#01", rows.first().text("contractNote"))
        assertEquals(101.71, rows.first().getDouble("amount"))
        assertEquals(listOf("cash-receipt", "fee", "coupon"), movements.map { it.text("kind") })
        assertEquals(listOf("credit", "debit", "credit"), movements.map { it.text("direction") })
        assertEquals(listOf(1, 2, 4), movements.map { it.optInt("rowNumber") })
        assertEquals(
            listOf("kind", "parser", "broker", "currency", "fromDate", "toDate", "rows", "movements", "usedOcr"),
            result.element().keys.toList(),
        )
    }

    @Test
    fun statementFinancialColumnAndPeriodAmbiguitiesStillFailClosed() {
        val invalid =
            listOf(
                statement.replace("Balance (RWF)", "Balance (USD)"),
                statement.replace("31-Jan-2026", "01-Jan-2026"),
                statement.replace("101.71 0.00", "101.71 1.00"),
                statement.replace("1 @ 100.00", "1.5 @ 100.00"),
                statement.replace("101.71 0.00", "- 101.71 0.00"),
                statement.replace("101.71 0.00", "101.71 0.00\n101.71 0.00"),
                statement + "\nOpening Balance As On 01-01-2026",
            )
        for (text in invalid) assertFailsWith<DocumentParseException> { InvestmentDocumentRules.parseStatement(text) }
    }
}
