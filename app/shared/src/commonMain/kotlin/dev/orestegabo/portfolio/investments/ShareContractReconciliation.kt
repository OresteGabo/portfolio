package dev.orestegabo.portfolio.investments

internal enum class ShareContractValueKind {
    TEXT,
    DATE,
    QUANTITY,
    MONEY,
}

/** A closed set of reviewed document terms; adding one requires choosing its numeric/display policy. */
internal enum class ShareContractField(val wireName: String, val valueKind: ShareContractValueKind) {
    ISIN("isin", ShareContractValueKind.TEXT),
    TICKER("ticker", ShareContractValueKind.TEXT),
    CURRENCY("currency", ShareContractValueKind.TEXT),
    EXCHANGE("exchange", ShareContractValueKind.TEXT),
    SECURITY_NAME("securityName", ShareContractValueKind.TEXT),
    TRADE_DATE("tradeDate", ShareContractValueKind.DATE),
    SETTLEMENT_DATE("settlementDate", ShareContractValueKind.DATE),
    BROKER("broker", ShareContractValueKind.TEXT),
    CONTRACT_NOTE("contractNote", ShareContractValueKind.TEXT),
    CDS_ACCOUNT("cdsAccountNo", ShareContractValueKind.TEXT),
    CDS_REFERENCE("cdsReference", ShareContractValueKind.TEXT),
    TRADE_REPORT("tradeReportId", ShareContractValueKind.TEXT),
    SHARES("shares", ShareContractValueKind.QUANTITY),
    PRICE_PER_SHARE("pricePerShare", ShareContractValueKind.MONEY),
    GROSS_CONSIDERATION("grossConsideration", ShareContractValueKind.MONEY),
    BROKERAGE_COMMISSION("brokerageCommission", ShareContractValueKind.MONEY),
    RSE_FEE("rseTransactionFee", ShareContractValueKind.MONEY),
    CSD_LEVY("csdTransactionLevy", ShareContractValueKind.MONEY),
    CMA_FEE("cmaTransactionFee", ShareContractValueKind.MONEY),
    TOTAL_CHARGES("totalCharges", ShareContractValueKind.MONEY),
    NET_PAYABLE("netAmountPayable", ShareContractValueKind.MONEY),
}

/** Personal notes, server IDs and derived valuations are not PDF corrections. */
internal fun shareContractChangedFields(saved: JsonRecord, incoming: JsonRecord): List<ShareContractField> =
    ShareContractField.entries.filter { field ->
        val key = field.wireName
        when (field.valueKind) {
            ShareContractValueKind.TEXT,
            ShareContractValueKind.DATE -> saved.text(key).trim() != incoming.text(key).trim()
            ShareContractValueKind.QUANTITY,
            ShareContractValueKind.MONEY ->
                saved.has(key) != incoming.has(key) ||
                    saved.has(key) && saved.optDouble(key, Double.NaN) != incoming.optDouble(key, Double.NaN)
        }
    }

private fun JsonRecord.contractText(field: ShareContractField): String = text(field.wireName)

/** ISIN establishes identity. The exact historic BK alias is supported without rewriting source evidence. */
internal fun sameShareContractSecurity(saved: JsonRecord, incoming: JsonRecord): Boolean =
    SupportedCurrency.fromCodeOrNull(incoming.contractText(ShareContractField.CURRENCY)) == SupportedCurrency.RWF &&
        SupportedCurrency.fromCodeOrNull(saved.contractText(ShareContractField.CURRENCY)) == SupportedCurrency.RWF &&
        sameShareContractIsin(saved, incoming) &&
        saved.contractText(ShareContractField.TICKER).equals(incoming.contractText(ShareContractField.TICKER), true)

private fun sameShareContractIsin(saved: JsonRecord, incoming: JsonRecord): Boolean {
    val old = saved.contractText(ShareContractField.ISIN).trim().uppercase()
    val new = incoming.contractText(ShareContractField.ISIN).trim().uppercase()
    if (old.isEmpty() || new.isEmpty()) return false
    return old == new ||
        RseEquity.fromTickerOrNull(saved.contractText(ShareContractField.TICKER)) == RseEquity.BOK &&
            RseEquity.fromTickerOrNull(incoming.contractText(ShareContractField.TICKER)) == RseEquity.BOK &&
            RseEquity.fromIsinOrNull(old) == RseEquity.BOK &&
            RseEquity.fromIsinOrNull(new) == RseEquity.BOK
}

/** A changed date does not turn the same broker contract/report into a new purchase. */
internal fun sameShareContractReference(saved: JsonRecord, incoming: JsonRecord): Boolean {
    if (!saved.contractText(ShareContractField.TICKER).equals(incoming.contractText(ShareContractField.TICKER), true))
        return false
    val contract = incoming.contractText(ShareContractField.CONTRACT_NOTE).trim()
    val report = incoming.contractText(ShareContractField.TRADE_REPORT).trim()
    return contract.isNotEmpty() &&
        saved.contractText(ShareContractField.CONTRACT_NOTE).trim().equals(contract, true) &&
        saved
            .contractText(ShareContractField.BROKER)
            .trim()
            .equals(incoming.contractText(ShareContractField.BROKER).trim(), true) ||
        report.isNotEmpty() && saved.contractText(ShareContractField.TRADE_REPORT).trim().equals(report, true)
}

/** Broader candidates require an explicit choice; equal quantities/prices never automatically merge purchases. */
internal fun shareContractCorrectionCandidates(incoming: JsonRecord, holdings: List<JsonRecord>): List<JsonRecord> =
    holdings
        .filter { it.text("id").isNotBlank() && sameShareContractSecurity(it, incoming) }
        .sortedByDescending { sameShareContractReference(it, incoming) }
