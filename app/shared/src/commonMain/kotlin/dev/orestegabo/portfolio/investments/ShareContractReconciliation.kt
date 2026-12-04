package dev.orestegabo.portfolio.investments

private val bkCompatibleShareIsins = setOf("RW000A1JCYA", "RW000A1JCYA5")

/** Document fields only: user notes, status, server IDs and derived valuations are not PDF corrections. */
internal val shareContractTextFields =
    listOf(
        "isin",
        "ticker",
        "currency",
        "exchange",
        "securityName",
        "tradeDate",
        "settlementDate",
        "broker",
        "contractNote",
        "cdsAccountNo",
        "cdsReference",
        "tradeReportId",
    )
internal val shareContractNumberFields =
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
    )

internal fun shareContractChangedFields(saved: JsonRecord, incoming: JsonRecord): List<String> =
    shareContractTextFields.filter { saved.text(it).trim() != incoming.text(it).trim() } +
        shareContractNumberFields.filter { key ->
            saved.has(key) != incoming.has(key) ||
                saved.has(key) && saved.optDouble(key, Double.NaN) != incoming.optDouble(key, Double.NaN)
        }

/** ISIN establishes identity. The exact historic BK alias is supported without rewriting source evidence. */
internal fun sameShareContractSecurity(saved: JsonRecord, incoming: JsonRecord): Boolean =
    incoming.text("currency") == "RWF" &&
        saved.text("currency") == "RWF" &&
        sameShareContractIsin(saved, incoming) &&
        saved.text("ticker").equals(incoming.text("ticker"), true)

private fun sameShareContractIsin(saved: JsonRecord, incoming: JsonRecord): Boolean {
    val old = saved.text("isin").trim().uppercase()
    val new = incoming.text("isin").trim().uppercase()
    if (old.isEmpty() || new.isEmpty()) return false
    return old == new ||
        saved.text("ticker") == "BOK" &&
            incoming.text("ticker") == "BOK" &&
            old in bkCompatibleShareIsins &&
            new in bkCompatibleShareIsins
}

/** A changed date does not turn the same broker contract/report into a new purchase. */
internal fun sameShareContractReference(saved: JsonRecord, incoming: JsonRecord): Boolean {
    if (!saved.text("ticker").equals(incoming.text("ticker"), true)) return false
    val contract = incoming.text("contractNote").trim()
    val report = incoming.text("tradeReportId").trim()
    return contract.isNotEmpty() &&
        saved.text("contractNote").trim().equals(contract, true) &&
        saved.text("broker").trim().equals(incoming.text("broker").trim(), true) ||
        report.isNotEmpty() && saved.text("tradeReportId").trim().equals(report, true)
}

/** Broader candidates require an explicit choice; equal quantities/prices never automatically merge purchases. */
internal fun shareContractCorrectionCandidates(incoming: JsonRecord, holdings: List<JsonRecord>): List<JsonRecord> =
    holdings
        .filter { it.text("id").isNotBlank() && sameShareContractSecurity(it, incoming) }
        .sortedByDescending { sameShareContractReference(it, incoming) }
