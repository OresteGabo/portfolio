package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Synthetic contracts characterize existing parsing and validation, including numeric edge cases. */
class EquityDocumentRulesTest {
    private val contract =
        """
        BK CAPITAL
        EQUITY PURCHASE CONTRACT NOTE : SYNTHETIC-EQUITY#01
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

    private val optionalFields =
        listOf(
            "broker",
            "contractNote",
            "cdsAccountNo",
            "cdsReference",
            "tradeReportId",
        )

    private fun review(text: String = contract): JsonRecord = assertNotNull(InvestmentDocumentRules.parseEquity(text))

    private fun fields(): JsonRecord = review().getJSONObject("fields")

    private fun amounts(price: Double, gross: Double, charges: Double, net: Double): JsonRecord =
        fields()
            .put("pricePerShare", price)
            .put("grossConsideration", gross)
            .put("totalCharges", charges)
            .put("netAmountPayable", net)

    @Test
    fun acceptsEmptyOptionalFieldsAndZeroCharges() {
        val input = fields()
        optionalFields.forEach { input.put(it, "  ") }
        val result = assertNotNull(validateEquityDocument(input))
        optionalFields.forEach { assertEquals("", result.text(it), it) }
        for (key in
            listOf(
                "brokerageCommission",
                "rseTransactionFee",
                "csdTransactionLevy",
                "cmaTransactionFee",
                "totalCharges",
            )) {
            assertEquals(0.0, result.getDouble(key), key)
        }
    }

    @Test
    fun enforcesExistingTextLengthBoundsAfterTrimming() {
        val limits = listOf("securityName" to 160, "isin" to 32, "ticker" to 10) + optionalFields.map { it to 120 }
        for ((key, limit) in limits) {
            val atLimit = "A".repeat(limit)
            val accepted = assertNotNull(validateEquityDocument(fields().put(key, "  $atLimit  ")), key)
            assertEquals(atLimit, accepted.text(key), key)
            assertNull(validateEquityDocument(fields().put(key, "A".repeat(limit + 1))), key)
        }
        assertNotNull(validateEquityDocument(fields().put("isin", "A".repeat(8)).put("ticker", "AB")))
        assertNull(validateEquityDocument(fields().put("isin", "A".repeat(7))))
        assertNull(validateEquityDocument(fields().put("ticker", "A")))
        for (key in listOf("securityName", "isin", "ticker")) {
            assertNull(validateEquityDocument(fields().put(key, "  ")), key)
            assertNull(validateEquityDocument(fields().put(key, 123)), key)
        }
    }

    @Test
    fun validationIsCaseSensitiveWhileDocumentLabelsAndDatesIgnoreCase() {
        for ((key, value) in
            listOf(
                "ticker" to "bok",
                "isin" to "rw000a1jcya",
                "exchange" to "rse",
                "currency" to "rwf",
                "instrumentType" to "Equity",
            )) {
            assertNull(validateEquityDocument(fields().put(key, value)), key)
        }
        val parsed = review(contract.lowercase()).getJSONObject("fields")
        assertEquals("BOK", parsed.text("ticker"))
        assertEquals("bank of kigali", parsed.text("securityName"))
        assertEquals("2026-09-24", parsed.text("tradeDate"))
        assertNotNull(validateEquityDocument(parsed))
    }

    @Test
    fun retainsNumericCeilingPositivePricesWholeSharesAndNumericJsonRequirements() {
        assertNotNull(validateEquityDocument(amounts(1e13, 1e13, 0.0, 1e13)))
        assertNull(validateEquityDocument(amounts(1e13 + 1, 1e13 + 1, 0.0, 1e13 + 1)))
        assertNull(validateEquityDocument(fields().put("shares", 0)))
        assertNull(validateEquityDocument(fields().put("pricePerShare", 0)))
        assertNull(
            validateEquityDocument(
                fields().put("shares", 1.5).put("grossConsideration", 150).put("netAmountPayable", 150),
            ),
        )
        assertNull(validateEquityDocument(fields().put("brokerageCommission", -0.01)))
        for (key in
            listOf(
                "shares",
                "pricePerShare",
                "grossConsideration",
                "brokerageCommission",
                "rseTransactionFee",
                "csdTransactionLevy",
                "cmaTransactionFee",
                "totalCharges",
                "netAmountPayable",
            )) {
            assertNull(validateEquityDocument(fields().put(key, fields().text(key))), key)
        }
    }

    @Test
    fun preservesActualDoubleToleranceOutcomesWithoutAddingAnEpsilon() {
        assertNotNull(validateEquityDocument(amounts(1.0, 1.0, 0.0, 1.01)))
        // The existing subtraction 1.02 - 1.0 is slightly greater than the Double literal .02.
        assertNull(validateEquityDocument(amounts(1.0, 1.0, 0.0, 1.02)))
        assertNull(validateEquityDocument(amounts(1.0, 1.0, 0.0, 1.03)))
        // These are direct validator inputs: parser token precision is a separate existing rule.
        // Against zero, .02 is the exact same Double value as the comparison threshold.
        assertNotNull(validateEquityDocument(amounts(0.001, 0.0, 0.0, 0.02)))
        assertNotNull(validateEquityDocument(amounts(0.001, 0.02, 0.0, 0.02)))
        assertNotNull(validateEquityDocument(amounts(0.001, 0.0, 0.02, 0.02)))
        assertNull(validateEquityDocument(amounts(0.001, 0.021, 0.0, 0.02)))
        assertNull(validateEquityDocument(amounts(0.001, 0.0, 0.021, 0.02)))
    }

    @Test
    fun repeatedEquivalentLabelsKeepFirstTrimmedCaptureAndConflictsAreRejected() {
        val expression = """Security\s+Name\s*:\s*([^\n]+)"""
        assertEquals("First Name", capture("Security Name :   First Name  \nsecurity name : first name", expression))
        assertFailsWith<DocumentParseException> {
            capture("Security Name : First Name\nSecurity Name : Different Name", expression)
        }
        val duplicate = review(contract + "\nsecurity name : bank of kigali\n")
        assertEquals("BANK OF KIGALI", duplicate.getJSONObject("fields").text("securityName"))
        assertFailsWith<DocumentParseException> {
            review(contract + "\nSecurity Name : OTHER SYNTHETIC COMPANY\n")
        }
    }

    @Test
    fun missingAmountsRemainIntegerJsonZeroAndMissingFieldsKeepTheirOrder() {
        val labels =
            listOf(
                "Gross Consideration",
                "Brokerage Commission",
                "RSE Transaction Fee",
                "CSD Transaction Levy",
                "CMA Transaction Fee",
                "Total Charges",
                "NET AMOUNT PAYABLE",
            )
        val incomplete =
            contract
                .replace("No. of Shares : 1", "No. of Shares : unreadable")
                .replace("Price : 100.00", "Price : unreadable")
                .lines()
                .filterNot { line -> labels.any { line.startsWith(it) } }
                .joinToString("\n")
        val parsed = review(incomplete)
        val values = parsed.getJSONObject("fields")
        for (key in
            listOf(
                "shares",
                "pricePerShare",
                "grossConsideration",
                "brokerageCommission",
                "rseTransactionFee",
                "csdTransactionLevy",
                "cmaTransactionFee",
                "totalCharges",
                "netAmountPayable",
            )) {
            assertEquals("0", values.element()[key].toString(), key)
        }
        val missing = parsed.getJSONArray("missingFields")
        assertEquals(
            listOf(
                "gross consideration",
                "brokerage commission",
                "rse transaction fee",
                "csd transaction levy",
                "cma transaction fee",
                "total charges",
                "net amount payable",
                "number of shares",
                "share price",
            ),
            (0 until missing.length()).map(missing::getString),
        )
    }

    @Test
    fun keepsReviewParsedFieldsAndValidatedFieldsInTheirExistingJsonOrder() {
        val parsed = review()
        assertEquals(
            listOf("kind", "parser", "fields", "missingFields", "warnings", "usedOcr"),
            parsed.element().keys.toList(),
        )
        val values = parsed.getJSONObject("fields")
        assertEquals(
            listOf(
                "instrumentType",
                "exchange",
                "currency",
                "status",
                "notes",
                "contractNote",
                "securityName",
                "isin",
                "tradeDate",
                "settlementDate",
                "shares",
                "pricePerShare",
                "broker",
                "cdsAccountNo",
                "cdsReference",
                "tradeReportId",
                "ticker",
                "grossConsideration",
                "brokerageCommission",
                "rseTransactionFee",
                "csdTransactionLevy",
                "cmaTransactionFee",
                "totalCharges",
                "netAmountPayable",
            ),
            values.element().keys.toList(),
        )
        assertEquals(
            listOf(
                "instrumentType",
                "securityName",
                "isin",
                "ticker",
                "exchange",
                "currency",
                "tradeDate",
                "settlementDate",
                "shares",
                "pricePerShare",
                "grossConsideration",
                "brokerageCommission",
                "rseTransactionFee",
                "csdTransactionLevy",
                "cmaTransactionFee",
                "totalCharges",
                "netAmountPayable",
                "broker",
                "contractNote",
                "cdsAccountNo",
                "cdsReference",
                "tradeReportId",
                "status",
                "notes",
            ),
            assertNotNull(validateEquityDocument(values)).element().keys.toList(),
        )
    }

    @Test
    fun conflictingCapturesStillPrecedeTheLateCurrencyAndExchangeChecks() {
        val noCurrencyWithConflict =
            contract.replace("All figures are in RWF", "") + "\nSecurity Name : OTHER SYNTHETIC COMPANY\n"
        assertFailsWith<DocumentParseException> {
            InvestmentDocumentRules.parseEquity(noCurrencyWithConflict)
        }
        val noExchangeWithConflict = contract.replace("Exchange : RSE", "") + "\nTotal Charges 1.00\n"
        assertFailsWith<DocumentParseException> {
            InvestmentDocumentRules.parseEquity(noExchangeWithConflict)
        }
        assertNull(InvestmentDocumentRules.parseEquity(contract.replace("All figures are in RWF", "")))
        assertNull(InvestmentDocumentRules.parseEquity(contract.replace("Exchange : RSE", "")))
    }

    @Test
    fun unsupportedBrokerIsRejectedBeforeCapturesButMixedFamiliesAreCheckedFirst() {
        val unsupported = contract.replace("BK CAPITAL", "OTHER BROKER") + "\nSecurity Name : OTHER SYNTHETIC COMPANY\n"
        assertNull(InvestmentDocumentRules.parseEquity(unsupported))
        assertFailsWith<DocumentParseException> {
            InvestmentDocumentRules.parseEquity(unsupported + "\nCLIENT STATEMENT\n")
        }
    }

    @Test
    fun absentAndNullOptionalTextRemainEmptyWhileOtherJsonShapesAreRejected() {
        val withoutOptionalText = JsonRecord(JsonObject(fields().element().filterKeys { it !in optionalFields }))
        val normalized = assertNotNull(validateEquityDocument(withoutOptionalText))
        optionalFields.forEach { assertEquals("", normalized.text(it), it) }
        for (key in optionalFields) {
            assertEquals("", assertNotNull(validateEquityDocument(fields().put(key, null))).text(key), key)
            for (invalid in listOf(123, true, JsonRecord(), JsonList())) {
                assertNull(validateEquityDocument(fields().put(key, invalid)), key)
            }
        }
        for (key in
            listOf(
                "shares",
                "pricePerShare",
                "grossConsideration",
                "brokerageCommission",
                "rseTransactionFee",
                "csdTransactionLevy",
                "cmaTransactionFee",
                "totalCharges",
                "netAmountPayable",
            )) {
            val absent = JsonRecord(JsonObject(fields().element().filterKeys { it != key }))
            assertNull(validateEquityDocument(absent), key)
            for (invalid in listOf(null, true, JsonRecord(), JsonList())) {
                assertNull(validateEquityDocument(fields().put(key, invalid)), key)
            }
        }
    }

    @Test
    fun incompleteReviewsKeepOcrWarningsWithoutAddingTheTotalsWarning() {
        fun warnings(value: JsonRecord): List<String> {
            val values = value.getJSONArray("warnings")
            return (0 until values.length()).map(values::getString)
        }
        val incomplete = contract.replace("No. of Shares : 1", "No. of Shares : unreadable")
        assertEquals(emptyList(), warnings(review(incomplete)))
        val ocrWarning = "Text recognition was used. Check every number against your PDF."
        assertEquals(
            listOf(ocrWarning),
            warnings(assertNotNull(InvestmentDocumentRules.parseEquity(incomplete, usedOcr = true))),
        )
        val inconsistent = contract.replace("NET AMOUNT PAYABLE 100.00", "NET AMOUNT PAYABLE 101.00")
        val totalsWarning = "The extracted totals or dates do not agree. Correct them before saving."
        assertEquals(listOf(totalsWarning), warnings(review(inconsistent)))
        assertEquals(
            listOf(ocrWarning, totalsWarning),
            warnings(assertNotNull(InvestmentDocumentRules.parseEquity(inconsistent, usedOcr = true))),
        )
    }

    @Test
    fun repeatedImportsDoNotRetainOtherDocumentsReferencesOrReviewState() {
        val first =
            assertNotNull(
                InvestmentDocumentRules.parseEquity(
                    contract + "\nCDS Account No. : SYNTHETICACC\n",
                    usedOcr = true,
                ),
            )
        val originalFirstResult = first.toString()
        val incomplete = review(contract.replace("No. of Shares : 1", "No. of Shares : unreadable"))
        assertEquals(1, incomplete.getJSONArray("missingFields").length())
        val next = review()
        assertEquals("", next.getJSONObject("fields").text("cdsAccountNo"))
        assertEquals(0, next.getJSONArray("missingFields").length())
        assertEquals(0, next.getJSONArray("warnings").length())
        assertEquals(false, next.optBoolean("usedOcr"))
        assertEquals(originalFirstResult, first.toString())
    }

    @Test
    fun validationPublishesDoubleNumbersAndForcesActiveStatusAndEmptyNotes() {
        val integers =
            mapOf(
                "shares" to 1,
                "pricePerShare" to 100,
                "grossConsideration" to 100,
                "brokerageCommission" to 0,
                "rseTransactionFee" to 0,
                "csdTransactionLevy" to 0,
                "cmaTransactionFee" to 0,
                "totalCharges" to 0,
                "netAmountPayable" to 100,
            )
        val input = fields().put("status", "submitted").put("notes", "Synthetic draft")
        integers.forEach { (key, value) -> input.put(key, value) }
        val normalized = assertNotNull(validateEquityDocument(input))
        integers.forEach { (key, value) ->
            assertEquals("$value.0", normalized.element()[key].toString(), key)
        }
        assertEquals("active", normalized.text("status"))
        assertEquals("", normalized.text("notes"))
    }

    @Test
    fun validationDoesNotTrimRawMarketCurrencyTypeOrDateFields() {
        for ((key, value) in
            listOf(
                "exchange" to "RSE",
                "currency" to "RWF",
                "instrumentType" to "equity",
                "tradeDate" to "2026-09-24",
                "settlementDate" to "2026-09-28",
            )) {
            assertNull(validateEquityDocument(fields().put(key, " $value ")), key)
        }
    }

    @Test
    fun presentZeroAmountsRemainDoubleJsonWhileUnreadAmountsUseIntegerJsonZero() {
        val zero = contract.replace("No. of Shares : 1", "No. of Shares : 0").replace("Price : 100.00", "Price : 0.00")
        val present = review(zero).getJSONObject("fields")
        for (key in listOf("shares", "pricePerShare", "brokerageCommission")) {
            assertEquals("0.0", present.element()[key].toString(), key)
        }
        val unread =
            contract
                .replace("No. of Shares : 1", "No. of Shares : unreadable")
                .replace("Price : 100.00", "Price : unreadable")
                .replace("Brokerage Commission 0.0000% 0.00", "Brokerage Commission 0.0000% unreadable")
        val absent = review(unread)
        for (key in listOf("shares", "pricePerShare", "brokerageCommission")) {
            assertEquals("0", absent.getJSONObject("fields").element()[key].toString(), key)
        }
        val missing = absent.getJSONArray("missingFields")
        assertEquals(
            listOf("brokerage commission", "number of shares", "share price"),
            (0 until missing.length()).map(missing::getString),
        )
    }

    @Test
    fun fractionalParsedSharesRemainPresentAndProduceTheConsistencyWarning() {
        val fractional =
            contract
                .replace("No. of Shares : 1", "No. of Shares : 1.5")
                .replace("Gross Consideration 1 @ 100.00 100.00", "Gross Consideration 1.5 @ 100.00 150.00")
                .replace("NET AMOUNT PAYABLE 100.00", "NET AMOUNT PAYABLE 150.00")
        val parsed = review(fractional)
        assertEquals(1.5, parsed.getJSONObject("fields").getDouble("shares"))
        assertEquals(0, parsed.getJSONArray("missingFields").length())
        assertEquals(1, parsed.getJSONArray("warnings").length())
        assertEquals(
            "The extracted totals or dates do not agree. Correct them before saving.",
            parsed.getJSONArray("warnings").getString(0),
        )
        assertNull(validateEquityDocument(parsed.getJSONObject("fields")))
    }

    @Test
    fun numericZeroSecurityNamesRetainTheirExistingMissingFieldClassification() {
        for (name in listOf("0", "0.0", "000", "0e1", "-0")) {
            val parsed = review(contract.replace("BANK OF KIGALI", name))
            assertEquals(name, parsed.getJSONObject("fields").text("securityName"))
            val missing = parsed.getJSONArray("missingFields")
            assertEquals(listOf("security name"), (0 until missing.length()).map(missing::getString), name)
            assertEquals(0, parsed.getJSONArray("warnings").length(), name)
        }
        for (name in listOf("123", "1e1", "NaN")) {
            val parsed = review(contract.replace("BANK OF KIGALI", name))
            assertEquals(name, parsed.getJSONObject("fields").text("securityName"))
            assertEquals(0, parsed.getJSONArray("missingFields").length(), name)
            assertEquals(0, parsed.getJSONArray("warnings").length(), name)
            assertNotNull(validateEquityDocument(parsed.getJSONObject("fields")), name)
        }
    }

    @Test
    fun nonfiniteNumericJsonPrimitivesAreRejectedWithoutThrowing() {
        for (key in
            listOf(
                "shares",
                "pricePerShare",
                "grossConsideration",
                "brokerageCommission",
                "rseTransactionFee",
                "csdTransactionLevy",
                "cmaTransactionFee",
                "totalCharges",
                "netAmountPayable",
            )) {
            for (number in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
                // JsonElement injection exercises validation independently of JsonRecord's Number guard.
                assertNull(validateEquityDocument(fields().put(key, JsonPrimitive(number))), key)
            }
        }
    }

    @Test
    fun validationAcceptsReadOnlyInputAndReturnsADetachedMutableResult() {
        val input = fields().readOnlyCopy()
        val original = input.toString()
        val normalized = assertNotNull(validateEquityDocument(input))
        normalized.put("securityName", "CHANGED SYNTHETIC NAME").put("shares", 2)
        assertEquals(original, input.toString())
        assertEquals("BANK OF KIGALI", input.text("securityName"))
        assertEquals(1.0, input.getDouble("shares"))
        val second = assertNotNull(validateEquityDocument(input))
        assertEquals("BANK OF KIGALI", second.text("securityName"))
        assertEquals(1.0, second.getDouble("shares"))
    }
}
