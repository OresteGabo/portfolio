package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Common Kotlin characterization; these checks freeze existing rules rather than define new policies. */
class DocumentParsingPortabilityTest {
    @Test
    fun legacyRoundingUsesTheExistingHalfOffsetAndFloorRule() {
        for ((input, expected) in
            listOf(
                0.49 to 0.0,
                0.5 to 1.0,
                1.5 to 2.0,
                2.5 to 3.0,
                -0.5 to 0.0,
                -1.5 to -1.0,
                -2.5 to -2.0,
            )) {
            assertEquals(expected, roundUsingHalfOffset(input), input.toString())
        }
    }

    @Test
    fun legacyRoundingKeepsItsSignedZeroAndLargeDoubleBehavior() {
        for (input in listOf(-0.0, -0.1, -0.5, Double.MIN_VALUE, -Double.MIN_VALUE)) {
            assertEquals(0.0.toBits(), roundUsingHalfOffset(input).toBits(), input.toString())
        }
        // Adding .5 itself rounds at this Double spacing; no integer narrowing is intended.
        assertEquals(4_503_599_627_370_496.0, roundUsingHalfOffset(4_503_599_627_370_496.0))
        assertEquals(4_503_599_627_370_498.0, roundUsingHalfOffset(4_503_599_627_370_497.0))
        assertEquals(9_007_199_254_740_992.0, roundUsingHalfOffset(9_007_199_254_740_991.0))
        assertEquals(Double.MAX_VALUE, roundUsingHalfOffset(Double.MAX_VALUE))
        assertEquals(-Double.MAX_VALUE, roundUsingHalfOffset(-Double.MAX_VALUE))
    }

    @Test
    fun legacyTwoDecimalRoundingRetainsBinaryArithmeticAndNegativeTieResults() {
        for ((input, expected) in
            listOf(
                0.004 to 0.0,
                0.005 to 0.01,
                0.006 to 0.01,
                -0.005 to 0.0,
                -0.006 to -0.01,
                1.005 to 1.0,
                2.675 to 2.68,
                -2.675 to -2.67,
            )) {
            assertEquals(expected, cents(input), input.toString())
        }
        assertEquals(0.0.toBits(), cents(-0.005).toBits())
        assertEquals(10_000_000_000_000.0, cents(10_000_000_000_000.0))
        // The helper has no amount admission policy; multiplication can overflow first.
        assertEquals(Double.POSITIVE_INFINITY, cents(Double.MAX_VALUE))
    }

    @Test
    fun canonicalIsoDatesRetainLeapYearAndExactFormattingChecks() {
        for (valid in listOf("2028-02-29", "2000-02-29", "1900-03-01", "2200-01-01")) {
            assertTrue(validDocumentDate(valid), valid)
        }
        for (invalid in
            listOf(
                "2027-02-29",
                "1900-02-29",
                "2026-13-01",
                "2026-01-00",
                "2026-04-31",
                "2026-2-03",
                "2026-02-3",
                "2026/02/03",
                " 2026-02-03",
                "2026-02-03 ",
                "2026-02-03T00:00:00",
                "",
            )) {
            assertFalse(validDocumentDate(invalid), invalid)
        }
        assertEquals("2028-02-29", isoDocumentDate(2028, 2, 29))
        assertNull(isoDocumentDate(2027, 2, 29))
    }

    @Test
    fun equityDateExtractionKeepsItsExplicitlyUnboundedYearWindow() {
        assertNull(isoDocumentDate(1999, 12, 31))
        assertNull(isoDocumentDate(2200, 1, 1))
        assertEquals("1999-12-31", isoDocumentDate(1999, 12, 31, bounded = false))
        assertEquals("2200-01-01", isoDocumentDate(2200, 1, 1, bounded = false))
        for ((trade, settlement, expectedTrade, expectedSettlement) in
            listOf(
                listOf("31-Dec-1999", "01-Jan-2000", "1999-12-31", "2000-01-01"),
                listOf("01-Jan-2200", "02-Jan-2200", "2200-01-01", "2200-01-02"),
            )) {
            val fields = equityFields(trade, settlement)
            assertEquals(expectedTrade, fields.text("tradeDate"))
            assertEquals(expectedSettlement, fields.text("settlementDate"))
        }
    }

    @Test
    fun asciiContractLabelsAndEnglishMonthNamesRemainCaseInsensitive() {
        val monthNames =
            listOf(
                listOf("Jan", "January"),
                listOf("Feb", "February"),
                listOf("Mar", "March"),
                listOf("Apr", "April"),
                listOf("May"),
                listOf("Jun", "June"),
                listOf("Jul", "July"),
                listOf("Aug", "August"),
                listOf("Sep", "September"),
                listOf("Oct", "October"),
                listOf("Nov", "November"),
                listOf("Dec", "December"),
            )
        for ((index, aliases) in monthNames.withIndex()) {
            val month = (index + 1).toString().padStart(2, '0')
            for (name in aliases) {
                val fields = equityFields("01-$name-2026", "02-$name-2026")
                assertEquals("2026-$month-01", fields.text("tradeDate"), name)
                assertEquals("2026-$month-02", fields.text("settlementDate"), name)
                assertEquals("BOK", fields.text("ticker"), name)
            }
        }
        assertEquals("", equityFields("02-Februar-2026", "03-Mar-2026").text("tradeDate"))
        assertEquals("", equityFields("29-Feb-2027", "01-Mar-2027").text("tradeDate"))
        assertEquals("", equityFields("02.12.2026", "03-Dec-2026").text("tradeDate"))
    }

    @Test
    fun documentNumbersRetainTheirFixedCommaGroupingAndDotDecimalGrammar() {
        for ((token, expected) in
            listOf(
                "0" to 0.0,
                "0.00" to 0.0,
                "1234.56" to 1234.56,
                "1,234.56" to 1234.56,
                "12,345,678.9" to 12_345_678.9,
                "0001.20" to 1.2,
            )) {
            assertEquals(expected, documentNumber(token), token)
        }
        for (token in
            listOf(
                "-1.00",
                "+1.00",
                "1e2",
                "1,23",
                "12,34.56",
                "1,234,56",
                "1.234,56",
                "1 234.56",
                " 1.00",
                "1.00 ",
                ".5",
                "1.",
                "1_000",
                "NaN",
                "Infinity",
                "",
            )) {
            assertNull(documentNumber(token), token)
        }
        assertNull(documentNumber(null))
    }

    @Test
    fun documentNumberPrecisionAndScaledIntegerLimitsRemainIndependent() {
        val expected = listOf(1.2, 1.22, 1.222, 1.2222, 1.22222, 1.222222)
        for (precision in 1..6) {
            val token = "1." + "2".repeat(precision)
            assertEquals(expected[precision - 1], documentNumber(token, precision), token)
            assertNull(documentNumber(token + "2", precision), token)
        }
        assertNull(documentNumber("1", decimals = 0))
        assertNull(documentNumber("1", decimals = 7))
        assertNull(documentNumber("1.234"))
        assertEquals(1e13, documentNumber("10,000,000,000,000.00"))
        assertNull(documentNumber("10,000,000,000,000.01"))
        assertNotNull(documentNumber("9007199254.740991", decimals = 6))
        assertNull(documentNumber("9007199254.740992", decimals = 6))
        assertNull(documentNumber("10000000000000", decimals = 6))
        assertNull(documentNumber("999999999999999999999999999"))
    }

    private fun equityFields(trade: String, settlement: String): JsonRecord {
        // Missing fees deliberately keep this a partial proposal; only date/label behavior is asserted.
        val text =
            """
            BK CAPITAL
            EQUITY PURCHASE CONTRACT NOTE : SYNTHETIC-PORTABILITY#01
            Trade Date : $trade Security Name : BANK OF KIGALI
            Settlement Date : $settlement ISIN Code : RW000A1JCYA
            No. of Shares : 1
            Exchange : RSE Price : 100.00
            All figures are in RWF
        """
                .trimIndent()
                .lowercase()
        return assertNotNull(InvestmentDocumentRules.parseEquity(text)).getJSONObject("fields")
    }
}
