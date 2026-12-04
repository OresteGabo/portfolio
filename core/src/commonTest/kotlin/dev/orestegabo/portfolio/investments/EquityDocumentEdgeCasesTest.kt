package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Synthetic edge cases distinguish blocked inputs from known parser ambiguities. */
class EquityDocumentEdgeCasesTest {
    private val contract =
        """
        BK CAPITAL
        EQUITY PURCHASE CONTRACT NOTE : SYNTHETIC-EDGE#01
        Trade Date : 24-Sep-2026 Security Name : BANK OF KIGALI
        Settlement Date : 28-Sep-2026 ISIN Code : RW000A1JCYA
        No. of Shares : 1
        Exchange : RSE Price : 100.00
        Gross Consideration 1 @ 100.00 100.00
        Brokerage Commission 0.0000% 0.00
        RSE Transaction Fee 0.0000% 0.00
        CSD Transaction Levy 0.0000% 0.00
        CMA Transaction Fee 0.0000% 0.00
        Total Charges 0.00
        NET AMOUNT PAYABLE 100.00
        All figures are in RWF
    """
            .trimIndent()

    private fun review(text: String): JsonRecord = assertNotNull(InvestmentDocumentRules.parseEquity(text))

    private fun missing(review: JsonRecord): List<String> {
        val values = review.getJSONArray("missingFields")
        return (0 until values.length()).map(values::getString)
    }

    private fun completeReview(text: String): JsonRecord {
        val result = review(text)
        assertEquals(emptyList(), missing(result))
        assertEquals(0, result.getJSONArray("warnings").length())
        assertNotNull(validateEquityDocument(result.getJSONObject("fields")))
        return result
    }

    @Test
    fun blankMalformedSaleAndMultipleContractEnvelopesAreNotPurchaseReviews() {
        for (text in
            listOf(
                "",
                " \t\r\n",
                "BK CAPITAL",
                "BK CAPITAL\nEQUITY PURCHASE CONTRACT NOTE",
                contract.replace("NOTE : SYNTHETIC-EDGE#01", "NOTE SYNTHETIC-EDGE#01"),
                contract.replace("EQUITY PURCHASE CONTRACT", "EQUITY SALE CONTRACT"),
                contract + "\nEQUITY SALE CONTRACT NOTE : SALE#01\n",
                contract + "\n" + contract.replace("SYNTHETIC-EDGE#01", "SYNTHETIC-EDGE#02"),
            )) {
            assertNull(InvestmentDocumentRules.parseEquity(text))
        }
    }

    @Test
    fun mixedDocumentFamiliesFailBeforeAnyPurchaseCanBeSelected() {
        for (other in
            listOf(
                "CLIENT STATEMENT",
                "TREASURY BOND APPLICATION FORM",
                "INVESTOR RESULTS",
                "SUMMARY MARKET RESULTS",
            )) {
            assertFailsWith<DocumentParseException> {
                InvestmentDocumentRules.parseEquity(contract + "\n$other\n")
            }
        }
    }

    @Test
    fun existingLookupPairsResolveWhileUnknownCodesRemainMissing() {
        val bok = completeReview(contract).getJSONObject("fields")
        assertEquals("BOK", bok.text("ticker"))
        assertEquals("RW000A1JCYA", bok.text("isin"))
        val imr =
            completeReview(
                    contract.replace("BANK OF KIGALI", "I&M BANK RWANDA").replace("RW000A1JCYA", "RW000A2DN989"),
                )
                .getJSONObject("fields")
        assertEquals("IMR", imr.text("ticker"))
        assertEquals("RW000A2DN989", imr.text("isin"))
        // Canonical company coverage lives in EquityCompanyPurchaseTest; unknown codes must still block saving.
        val unknown = "RWTESTUNKNOWN"
        val parsed = review(contract.replace("RW000A1JCYA", unknown))
        assertEquals(unknown, parsed.getJSONObject("fields").text("isin"))
        assertEquals("", parsed.getJSONObject("fields").text("ticker"))
        assertEquals(listOf("ticker"), missing(parsed))
    }

    @Test
    fun supportedDateSeparatorsAndCrLfRemainDistinctFromMalformedDates() {
        for (date in listOf("24-Sep-2026", "24/Sep/2026", "24 Sep 2026")) {
            val fields = completeReview(contract.replace("24-Sep-2026", date)).getJSONObject("fields")
            assertEquals("2026-09-24", fields.text("tradeDate"), date)
        }
        assertEquals(completeReview(contract).toString(), completeReview(contract.replace("\n", "\r\n")).toString())
        for (date in listOf("24--Sep-2026", "24-Septemberish-2026", "31-Sep-2026", "24-Sep-20260", "24/09/2026")) {
            val parsed = review(contract.replace("24-Sep-2026", date))
            assertEquals("", parsed.getJSONObject("fields").text("tradeDate"), date)
            assertEquals(listOf("trade date"), missing(parsed), date)
        }
    }

    @Test
    fun joinedGarbagePunctuationAndSeparatedFeeSignsDoNotBecomeValidAmounts() {
        for (token in listOf("1oops", "1%", "(1)", "1,0")) {
            assertEquals(
                listOf("number of shares"),
                missing(
                    review(
                        contract.replace("No. of Shares : 1", "No. of Shares : $token"),
                    ),
                ),
                token,
            )
        }
        for (token in listOf("100.00oops", "100.00%", "(100.00)", "100.00.0")) {
            assertEquals(
                listOf("share price"),
                missing(
                    review(
                        contract.replace("Price : 100.00", "Price : $token"),
                    ),
                ),
                token,
            )
        }
        for (token in listOf("0.00oops", "0.00%", "(0.00)", "0.000", "- 0.00", "+ 0.00")) {
            assertEquals(
                listOf("brokerage commission"),
                missing(
                    review(
                        contract.replace(
                            "Brokerage Commission 0.0000% 0.00",
                            "Brokerage Commission 0.0000% $token",
                        ),
                    ),
                ),
                token,
            )
        }
        for (isin in listOf("RW000A1JCYA?", "RW000A1JCYA-extra")) {
            assertEquals(listOf("ticker"), missing(review(contract.replace("RW000A1JCYA", isin))), isin)
        }
    }

    @Test
    fun duplicateAmountsAreLexicallyStrictEvenWhenTheirNumericValuesWouldAgree() {
        completeReview(contract + "\ntotal charges 0.00\nPrice : 100.00\n")
        for (extra in listOf("Total Charges 1.00", "Total Charges 0", "Price : 100.0")) {
            // Equal numeric meaning does not relax the existing duplicate-capture ambiguity rule.
            assertFailsWith<DocumentParseException>(extra) {
                InvestmentDocumentRules.parseEquity(contract + "\n$extra\n")
            }
        }
    }

    @Test
    fun whitespaceSeparatedFieldSuffixesCannotSilentlyBecomeValidValues() {
        for ((text, expectedMissing) in
            listOf(
                contract.replace("No. of Shares : 1", "No. of Shares : 1 ignored") to "number of shares",
                contract.replace("Price : 100.00", "Price : 100.00 ignored") to "share price",
                contract.replace("ISIN Code : RW000A1JCYA", "ISIN Code : RW000A1JCYA ignored") to "ticker",
            )) {
            val parsed = review(text)
            assertEquals(listOf(expectedMissing), missing(parsed))
            assertNull(validateEquityDocument(parsed.getJSONObject("fields")))
        }
    }

    @Test
    fun optionalReferencesKeepTheirFullPrintedIdentifiers() {
        val fields =
            completeReview(
                    contract +
                        "\n" +
                        """
            CDS Account No. : ACCOUNT-123
            CDS Ref. No. : REF/456
            Trade Report ID : 123ABC
        """
                            .trimIndent(),
                )
                .getJSONObject("fields")
        assertEquals("ACCOUNT-123", fields.text("cdsAccountNo"))
        assertEquals("REF/456", fields.text("cdsReference"))
        assertEquals("123ABC", fields.text("tradeReportId"))
    }

    @Test
    fun conflictingCurrencyOrExchangeNoticesBlockPurchaseRecognition() {
        for (extra in
            listOf(
                "All figures are in USD",
                "All figures are in EUR",
                "All figures are in RWF and USD",
                "Currency : USD",
                "Settlement Currency : USD",
                "Exchange : NSE",
                "Exchange : RSE/NSE",
            )) {
            assertNull(InvestmentDocumentRules.parseEquity(contract + "\n$extra\n"), extra)
        }
    }

    @Test
    fun recognizedAdjacentFieldsRemainSeparateWithoutDiscardingUnrecognizedSuffixes() {
        val sameLine =
            contract.replace(
                "No. of Shares : 1\nExchange : RSE Price : 100.00",
                "No. of Shares : 1 Exchange : RSE Price : 100.00",
            ) + "\nCDS Account No. : ACCOUNT-123 CDS Ref. No. : REF/456 Trade Report ID : 123ABC\n"
        val fields = completeReview(sameLine).getJSONObject("fields")
        assertEquals(1.0, fields.getDouble("shares"))
        assertEquals(100.0, fields.getDouble("pricePerShare"))
        assertEquals("ACCOUNT-123", fields.text("cdsAccountNo"))
        assertEquals("REF/456", fields.text("cdsReference"))
        assertEquals("123ABC", fields.text("tradeReportId"))

        val malformed = sameLine.replace("Price : 100.00", "Price : 100.00 extra")
        assertEquals(listOf("share price"), missing(review(malformed)))
        completeReview(contract.replace("ISIN Code :", "ISIN Code\n :"))
    }

    @Test
    fun emptyAdjacentReferenceDoesNotCaptureTheNextLabeledField() {
        val fields =
            completeReview(contract + "\nCDS Account No. : CDS Ref. No. : REF/456 Trade Report ID : 123ABC\n")
                .getJSONObject("fields")
        assertEquals("", fields.text("cdsAccountNo"))
        assertEquals("REF/456", fields.text("cdsReference"))
        assertEquals("123ABC", fields.text("tradeReportId"))
    }

    @Test
    fun repeatedSupportedMarketNoticesAndLabeledCurrencyKeepTheExistingRwfPurchase() {
        completeReview(contract + "\nAll figures are in RWF.\nExchange : RSE\nCurrency : RWF\n")
        completeReview(contract.replace("All figures are in RWF", "All figures are in RWF Currency : RWF"))
    }

    @Test
    fun emptyContractReferenceRemainsAnOptionalLocalField() {
        // Local validation permits this; it does not assert backend acceptance or document authenticity.
        val fields = completeReview(contract.replace("SYNTHETIC-EDGE#01", "")).getJSONObject("fields")
        assertEquals("", fields.text("contractNote"))
    }

    @Test
    fun eachFinancialReconciliationRejectsIndependentMismatches() {
        val chargedContract =
            contract
                .replace("Brokerage Commission 0.0000% 0.00", "Brokerage Commission 1.5000% 1.50")
                .replace("RSE Transaction Fee 0.0000% 0.00", "RSE Transaction Fee 0.1400% 0.14")
                .replace("CSD Transaction Levy 0.0000% 0.00", "CSD Transaction Levy 0.0500% 0.05")
                .replace("CMA Transaction Fee 0.0000% 0.00", "CMA Transaction Fee 0.0200% 0.02")
                .replace("Total Charges 0.00", "Total Charges 1.71")
                .replace("NET AMOUNT PAYABLE 100.00", "NET AMOUNT PAYABLE 101.71")
        val valid = completeReview(chargedContract).getJSONObject("fields")
        assertEquals(1.71, valid.getDouble("totalCharges"))
        assertEquals(101.71, valid.getDouble("netAmountPayable"))

        val mismatches =
            listOf(
                // Keep net = gross + charges so only shares × price disagrees with gross.
                chargedContract
                    .replace(
                        "Gross Consideration 1 @ 100.00 100.00",
                        "Gross Consideration 1 @ 100.00 101.00",
                    )
                    .replace("NET AMOUNT PAYABLE 101.71", "NET AMOUNT PAYABLE 102.71"),
                chargedContract
                    .replace("Total Charges 1.71", "Total Charges 2.71")
                    .replace("NET AMOUNT PAYABLE 101.71", "NET AMOUNT PAYABLE 102.71"),
                chargedContract.replace("NET AMOUNT PAYABLE 101.71", "NET AMOUNT PAYABLE 102.71"),
                chargedContract.replace(
                    "Brokerage Commission 1.5000% 1.50",
                    "Brokerage Commission 1.5000% 2.50",
                ),
            )
        for (text in mismatches) {
            val parsed = review(text)
            assertEquals(emptyList(), missing(parsed))
            val warnings = parsed.getJSONArray("warnings")
            assertEquals(1, warnings.length())
            assertEquals(
                "The extracted totals or dates do not agree. Correct them before saving.",
                warnings.getString(0),
            )
            assertNull(validateEquityDocument(parsed.getJSONObject("fields")))
        }
    }

    @Test
    fun unsupportedCurrencyCodeSuffixesMustNotInheritRwfAmounts() {
        // Regression: the former notice pattern recognized RWF as a prefix of another currency token.
        for (code in listOf("RWFX", "RWFFOO")) {
            assertNull(
                InvestmentDocumentRules.parseEquity(
                    contract.replace("All figures are in RWF", "All figures are in $code"),
                ),
                code,
            )
        }
    }

    @Test
    fun foreignCurrencyInAnyChargeRowCannotBeDiscardedBeforeReadingTheAmount() {
        val rows =
            mapOf(
                "Gross Consideration 1 @ 100.00 100.00" to "gross consideration",
                "Brokerage Commission 0.0000% 0.00" to "brokerage commission",
                "RSE Transaction Fee 0.0000% 0.00" to "rse transaction fee",
                "CSD Transaction Levy 0.0000% 0.00" to "csd transaction levy",
                "CMA Transaction Fee 0.0000% 0.00" to "cma transaction fee",
                "Total Charges 0.00" to "total charges",
                "NET AMOUNT PAYABLE 100.00" to "net amount payable",
            )
        for ((row, field) in rows) {
            for (currency in listOf("USD", "usd", "EUR", "GBP", "KES", "ZAR", "JPY", "$", "€", "¥", "RWFX")) {
                val changed = row.substringBeforeLast(' ') + " $currency " + row.substringAfterLast(' ')
                val parsed = review(contract.replace(row, changed))
                assertEquals(listOf(field), missing(parsed), "$field: $currency")
            }
        }
    }

    @Test
    fun chargeRowsKeepPercentagesQuantitiesAndExplicitRwandanFrancAmounts() {
        for (currency in listOf("RWF", "FRW", "rwf", "frw")) {
            val text =
                contract
                    .replace("Gross Consideration 1 @ 100.00 100.00", "Gross Consideration 1 @ 100.00 $currency 100.00")
                    .replace("Brokerage Commission 0.0000% 0.00", "Brokerage Commission 0.0000% $currency 0.00")
                    .replace("NET AMOUNT PAYABLE 100.00", "NET AMOUNT PAYABLE $currency 100.00")
            val fields = completeReview(text).getJSONObject("fields")
            assertEquals(100.0, fields.getDouble("grossConsideration"))
            assertEquals(0.0, fields.getDouble("brokerageCommission"))
            assertEquals(100.0, fields.getDouble("netAmountPayable"))
            assertEquals("RWF", fields.text("currency"))
        }
    }

    @Test
    fun aForeignCurrencySuffixCannotTurnTheUnitPriceIntoRwf() {
        val parsed = review(contract.replace("Price : 100.00", "Price : 100.00 USD"))
        assertEquals(listOf("share price"), missing(parsed))
    }

    @Test
    fun exactRwfNoticeStillAllowsOrdinaryTrailingPunctuationAndWhitespace() {
        for (notice in listOf("RWF", "RWF.", "RWF;", "RWF  ", "RWF\t", "RWF\n")) {
            completeReview(contract.replace("All figures are in RWF", "All figures are in $notice"))
        }
    }
}
