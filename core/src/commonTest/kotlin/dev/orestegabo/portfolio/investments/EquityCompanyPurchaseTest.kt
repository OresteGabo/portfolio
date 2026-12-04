package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Synthetic broker contracts exercise company identity through dispatch, review and financial validation. */
class EquityCompanyPurchaseTest {
    private data class Company(val ticker: String, val isin: String, val printedName: String)

    // Independent expectations from the RSE equity-market ISIN table, not the production lookup.
    private val companies =
        listOf(
            Company("BOK", "RW000A1JCYA5", "BK GROUP PLC"),
            Company("BLR", "RW000A1H63N6", "BRALIRWA PLC"),
            Company("IMR", "RW000A2DN989", "I&M BANK RWANDA PLC"),
            Company("CMR", "RW000A2QAPH5", "CIMERWA PLC"),
            Company("KCB", "KE0000000315", "KCB GROUP PLC"),
            Company("NMG", "KE0000000380", "NATION MEDIA GROUP PLC"),
            Company("USL", "KE0000000489", "UCHUMI SUPERMARKETS PLC"),
            Company("EQTY", "KE0000000554", "EQUITY GROUP HOLDINGS PLC"),
            Company("RHB", "ZAE000244737", "RH BOPHELO LIMITED"),
            Company("MTNR", "RW000A3CNNB4", "MTN RWANDACELL PLC"),
        )

    private fun contract(company: Company, isin: String = company.isin): String =
        """
        BK CAPITAL
        EQUITY PURCHASE CONTRACT NOTE : SYNTHETIC-COMPANY#01
        Trade Date : 02-Dec-2026 Security Name : ${company.printedName}
        Settlement Date : 04-Dec-2026 ISIN Code : $isin
        No. of Shares : 100
        Exchange : RSE Price : 100.00
        Gross Consideration 100 @ 100.00 10,000.00
        Brokerage Commission 1.5000% 150.00
        RSE Transaction Fee 0.1400% 14.00
        CSD Transaction Levy 0.0500% 5.00
        CMA Transaction Fee 0.0200% 2.00
        Total Charges 171.00
        NET AMOUNT PAYABLE 10,171.00
        All figures are in RWF
    """
            .trimIndent()

    private fun completeFields(text: String): JsonRecord {
        val parsed = InvestmentDocumentRules.parse(text)
        assertEquals("equity", parsed.text("kind"))
        assertEquals(0, parsed.getJSONArray("missingFields").length(), text)
        assertEquals(0, parsed.getJSONArray("warnings").length(), text)
        return assertNotNull(validateEquityDocument(parsed.getJSONObject("fields")))
    }

    @Test
    fun allTenCompaniesKeepTheirIdentityAndAmountsThroughPurchaseReviewAndValidation() {
        assertEquals(10, companies.size)
        for (company in companies) {
            val fields = completeFields(contract(company))
            assertEquals(company.ticker, fields.text("ticker"), company.printedName)
            assertEquals(company.isin, fields.text("isin"), company.ticker)
            assertEquals(company.printedName, fields.text("securityName"), company.ticker)
            assertEquals("RSE", fields.text("exchange"))
            assertEquals("RWF", fields.text("currency"))
            assertEquals("2026-12-02", fields.text("tradeDate"))
            assertEquals("2026-12-04", fields.text("settlementDate"))
            assertEquals(100.0, fields.getDouble("shares"))
            assertEquals(100.0, fields.getDouble("pricePerShare"))
            assertEquals(10_000.0, fields.getDouble("grossConsideration"))
            assertEquals(171.0, fields.getDouble("totalCharges"))
            assertEquals(10_171.0, fields.getDouble("netAmountPayable"))
        }
    }

    @Test
    fun canonicalAndLegacyBankIdentifiersKeepOriginalSourceIdentity() {
        val bank = companies.first()
        for (isin in listOf(bank.isin, "RW000A1JCYA")) {
            val fields = completeFields(contract(bank, isin))
            assertEquals("BOK", fields.text("ticker"))
            // An accepted legacy alias must not rewrite the document's printed identifier.
            assertEquals(isin, fields.text("isin"))
            assertEquals("SYNTHETIC-COMPANY#01", fields.text("contractNote"))
        }
    }

    @Test
    fun lowercaseDocumentIdentifiersResolveForEveryCompany() {
        for (company in companies) {
            val fields = completeFields(contract(company, company.isin.lowercase()))
            assertEquals(company.ticker, fields.text("ticker"))
            assertEquals(company.isin, fields.text("isin"))
        }
    }

    @Test
    fun knownIsinRemainsAuthoritativeWhenThePrintedCompanyNameVaries() {
        for (company in companies) {
            val printedName = "BROKER DISPLAY NAME FOR ${company.ticker}"
            val fields = completeFields(contract(company).replace(company.printedName, printedName))
            assertEquals(company.ticker, fields.text("ticker"))
            assertEquals(company.isin, fields.text("isin"))
            assertEquals(printedName, fields.text("securityName"))
        }
    }

    @Test
    fun unknownMalformedAndFormerCrystalTelecomCodesCannotGuessACompanyFromItsName() {
        val mtn = companies.single { it.ticker == "MTNR" }
        for (isin in listOf("RWTESTUNKNOWN", "RW000A14UYP4", "RW000A3CNNB4?", "RW000A3CNNB4-extra")) {
            val parsed = InvestmentDocumentRules.parse(contract(mtn, isin))
            val fields = parsed.getJSONObject("fields")
            assertEquals("", fields.text("ticker"), isin)
            assertEquals(listOf("ticker"), parsed.rowsOfMissingFields(), isin)
            assertNull(validateEquityDocument(fields), isin)
        }
    }

    @Test
    fun recognizingAnyCompanyDoesNotBypassFinancialReconciliation() {
        for (company in companies) {
            val text = contract(company).replace("NET AMOUNT PAYABLE 10,171.00", "NET AMOUNT PAYABLE 10,172.00")
            val parsed = InvestmentDocumentRules.parse(text)
            assertNull(validateEquityDocument(parsed.getJSONObject("fields")), company.ticker)
        }
    }

    @Test
    fun recognizingACompanyDoesNotAdmitSalesOtherBrokersOrAnotherCurrency() {
        for (company in companies) {
            val text = contract(company)
            for (unsupported in
                listOf(
                    text.replace("EQUITY PURCHASE", "EQUITY SALE"),
                    text.replace("BK CAPITAL", "OTHER BROKER"),
                    text.replace("All figures are in RWF", "All figures are in USD"),
                )) {
                assertNull(InvestmentDocumentRules.parseEquity(unsupported), company.ticker)
            }
        }
    }

    private fun JsonRecord.rowsOfMissingFields(): List<String> {
        val missing = getJSONArray("missingFields")
        return (0 until missing.length()).map(missing::getString)
    }
}
