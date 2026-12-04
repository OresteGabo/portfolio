package dev.orestegabo.portfolio.investments

/**
 * Verified RSE company identities, not an enum of all possible securities or bond ISINs. Identifiers come from the RSE
 * equity-market ISIN table: https://rse.rw/IMG/pdf/rwanda_stock_exchange_market_report_for_friday_19th_july_2024_.pdf
 */
enum class RseEquity(val ticker: String, val isin: String, vararg legacyIsins: String) {
    // Historical BK contracts use the shortened identifier. Never rewrite the PDF's printed value.
    BOK("BOK", "RW000A1JCYA5", "RW000A1JCYA"),
    IMR("IMR", "RW000A2DN989"),
    BLR("BLR", "RW000A1H63N6"),
    KCB("KCB", "KE0000000315"),
    NMG("NMG", "KE0000000380"),
    USL("USL", "KE0000000489"),
    EQTY("EQTY", "KE0000000554"),
    RHB("RHB", "ZAE000244737"),
    MTNR("MTNR", "RW000A3CNNB4"),
    CMR("CMR", "RW000A2QAPH5");

    private val sourceIdentifiers = setOf(isin, *legacyIsins)

    companion object {
        private val byIsin = entries.flatMap { equity -> equity.sourceIdentifiers.map { it to equity } }.toMap()
        private val byTicker = entries.associateBy(RseEquity::ticker)

        /** Exact lookup. Each caller retains its existing document or wire normalization policy. */
        fun fromIsinOrNull(value: String?): RseEquity? = value?.let(byIsin::get)

        fun fromTickerOrNull(value: String?): RseEquity? = value?.let(byTicker::get)
    }
}
