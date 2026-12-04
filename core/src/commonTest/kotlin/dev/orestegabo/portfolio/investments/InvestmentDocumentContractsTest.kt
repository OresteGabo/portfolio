package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InvestmentDocumentContractsTest {
    @Test
    fun documentKindsRoundTripTheirExistingWireValuesWithoutUsingEnumNames() {
        val expected =
            mapOf(
                InvestmentDocumentKind.BOND to "bond",
                InvestmentDocumentKind.EQUITY to "equity",
                InvestmentDocumentKind.BOND_APPLICATION to "bond-application",
                InvestmentDocumentKind.BOND_ISSUANCE to "bond-issuance",
                InvestmentDocumentKind.STATEMENT to "statement",
            )
        assertEquals(InvestmentDocumentKind.entries.toSet(), expected.keys)
        for ((kind, wire) in expected) {
            val stored = JsonRecord(JsonRecord().put("kind", kind.wireValue).toString())
            assertEquals(wire, stored.text("kind"))
            assertEquals(kind, InvestmentDocumentKind.fromWireOrNull(stored.text("kind")))
        }
        for (unknown in listOf(null, "", "unknown", "BOND", "Bond", " bond", "equity ", "bond_application")) {
            assertNull(InvestmentDocumentKind.fromWireOrNull(unknown), unknown)
        }
    }

    @Test
    fun supportedCurrencyAdmissionIsExactAndDoesNotConvertDocumentAliasesOrUnknownCodes() {
        val stored = JsonRecord(JsonRecord().put("currency", SupportedCurrency.RWF.code).toString())
        assertEquals("RWF", stored.text("currency"))
        assertEquals(SupportedCurrency.RWF, SupportedCurrency.fromCodeOrNull(stored.text("currency")))
        for (unknown in listOf(null, "", "USD", "FRW", "rwf", "Rwf", " RWF", "RWF ", "RWFX")) {
            assertNull(SupportedCurrency.fromCodeOrNull(unknown), unknown)
        }
    }

    @Test
    fun catalogueLookupsRoundTripKnownIsinsAndTickersWithoutRewritingIdentifiers() {
        assertEquals(10, RseEquity.entries.size)
        for (equity in RseEquity.entries) {
            assertEquals(equity, RseEquity.fromIsinOrNull(equity.isin))
            assertEquals(equity, RseEquity.fromTickerOrNull(equity.ticker))
            assertEquals(equity.ticker, JsonRecord().put("ticker", equity.ticker).text("ticker"))
        }
        assertEquals("RW000A1JCYA5", RseEquity.BOK.isin)
        assertEquals(RseEquity.BOK, RseEquity.fromIsinOrNull("RW000A1JCYA"))
        assertEquals(RseEquity.BOK, RseEquity.fromIsinOrNull("RW000A1JCYA5"))
        assertEquals("RW000A3CNNB4", RseEquity.MTNR.isin)
    }

    @Test
    fun unknownOrDifferentlyFormattedIdentifiersNeverAcquireACatalogueIdentity() {
        for (unknown in
            listOf(
                null,
                "",
                "RWTESTUNKNOWN",
                "RW000A14UYP4",
                "rw000a1h63n6",
                " RW000A1H63N6",
                "RW000A1H63N6 ",
                "RW000A1H63N6?",
            )) {
            assertNull(RseEquity.fromIsinOrNull(unknown), unknown)
        }
        for (unknown in listOf(null, "", "UNKNOWN", "blr", "BLR ", " BLR", "BRALIRWA")) {
            assertNull(RseEquity.fromTickerOrNull(unknown), unknown)
        }
    }
}
