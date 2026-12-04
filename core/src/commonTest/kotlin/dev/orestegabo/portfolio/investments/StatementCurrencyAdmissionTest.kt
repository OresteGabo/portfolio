package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class StatementCurrencyAdmissionTest {
    private val statement =
        """
        BK CAPITAL
        CLIENT STATEMENT
        From Date : 01-Jan-2026
        To Date : 31-Jan-2026
        Balance (RWF)
        Opening Balance As On 01-01-2026 0.00 0.00
        02-Jan-2026 Receipt FUNDING 0.00 200.00
        Closing Balance As On 31-01-2026
        """
            .trimIndent()

    @Test
    fun rwfStatementKeepsItsCurrencyAndMovementWithRepeatedSupportedDeclarations() {
        for (extra in
            listOf("", "Balance (rwf)", "Currency : RWF", "All figures are in RWF.", "Settlement Currency : RWF;")) {
            val result = assertNotNull(InvestmentDocumentRules.parseStatement(statement + "\n$extra\n"))
            assertEquals("RWF", result.text("currency"))
            assertEquals(1, result.rows("movements").size)
            assertEquals(200.0, result.rows("movements").single().getDouble("amount"))
        }
    }

    @Test
    fun foreignOrMixedBalanceCurrenciesCannotUseAnotherRwfHeading() {
        for (currency in listOf("USD", "usd", "EUR", "GBP", "KES", "ZAR", "RWF/USD", "RWF and EUR", "RWFX")) {
            assertFailsWith<DocumentParseException>(currency) {
                InvestmentDocumentRules.parseStatement(statement + "\nBalance ($currency)\n")
            }
            assertFailsWith<DocumentParseException>(currency) {
                InvestmentDocumentRules.parseStatement(statement.replace("Balance (RWF)", "Balance ($currency)"))
            }
        }
    }

    @Test
    fun foreignOrMixedCurrencyDeclarationsRejectEvenWhenTheBalanceHeadingIsRwf() {
        for (extra in
            listOf(
                "Currency : KES",
                "Settlement Currency : ZAR",
                "All figures are in usd",
                "All figures are in RWF and KES",
                "Currency : RWF/USD",
                "All figures are in RWF.\nCurrency : EUR",
                "Foreign amount in usd",
            )) {
            assertFailsWith<DocumentParseException>(extra) {
                InvestmentDocumentRules.parseStatement(statement + "\n$extra\n")
            }
        }
    }
}
