package dev.orestegabo.portfolio.investments

import kotlin.math.abs
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Pure validation and normalization for the on-device guest schema; no storage or network access. */
internal object GuestPortfolioSchema {
    const val WORKSPACE = "guest-personal"
    const val SCHEMA = 4

    private const val MAX_REVISION = 2_000_000_000.0
    private const val MAX_LEDGER_ENTRIES = 5000
    private const val MAX_LOCAL_RECORDS = 10_000
    private const val MAX_PENDING_FILES = 100
    private const val MAX_FIELD_CHARACTERS = 32_000
    private const val MAX_DOCUMENT_NAME_CHARACTERS = 240
    private const val MAX_BOND_PRICE_PERCENT = 1000

    // Preserve stated broker amounts under the existing Double comparison, without another epsilon.
    private const val SHARE_AMOUNT_TOLERANCE = 0.02
    private val localIdPattern = Regex("[A-Za-z0-9-]{1,80}")
    private val currencyPattern = Regex("[A-Z]{3}")
    private val documentDigestPattern = Regex("[a-f0-9]{64}")

    fun validId(id: String, kind: String) =
        id.startsWith("guest:$kind:") && id.removePrefix("guest:$kind:").matches(localIdPattern)

    fun validate(root: JsonRecord) {
        require(root.getDouble("revision") in 0.0..MAX_REVISION && root.getDouble("revision") % 1 == 0.0)
        val metadata = root.getJSONObject("metadata")
        for (key in listOf("createdAt", "updatedAt")) {
            require(Instant.parse(metadata.text(key)).toString().isNotEmpty())
        }
        validateLedger(root, metadata)
        validateCollections(root)
        require(
            root.rows("receipts").map { it.text("purchaseId") to it.text("dueDate") }.distinct().size ==
                root.rows("receipts").size,
        )
        validatePendingFiles(root)
        validateDocumentReferences(root)
    }

    private fun validateLedger(root: JsonRecord, metadata: JsonRecord) {
        val entries = metadata.rows("cashLedger")
        if (metadata.has("cashLedger")) {
            require(metadata.getJSONArray("cashLedger").length() == entries.size) { "Invalid cash ledger." }
        }
        require(entries.size <= MAX_LEDGER_ENTRIES && entries.map { it.text("id") }.distinct().size == entries.size)
        entries.forEach { entry ->
            require(
                entry.text("id").matches(localIdPattern) &&
                    calendarDate(entry.text("date")) != null &&
                    entry.getDouble("amount") >= 0,
            )
            require(
                CashLedgerKind.fromWireOrNull(entry.text("kind")) != null &&
                    entry.text("currency").matches(currencyPattern),
            )
            Instant.parse(entry.text("createdAt"))
        }
        entries
            .filter { CashLedgerKind.fromWireOrNull(it.text("kind"))?.requiresSharePurchase == true }
            .forEach { entry ->
                val lot = root.rows("holdings").singleOrNull { it.text("id") == entry.text("holdingId") }
                require(lot != null && lot.text("currency") == entry.text("currency"))
            }
        validateSaleAllocations(root, entries)
    }

    private fun validateSaleAllocations(root: JsonRecord, entries: List<JsonRecord>) {
        entries
            .filter { CashLedgerKind.fromWireOrNull(it.text("kind")) == CashLedgerKind.SALE }
            .groupBy { it.text("holdingId") }
            .forEach { (id, sales) ->
                val original = root.rows("holdings").single { it.text("id") == id }
                require(
                    sales.all {
                        it.getDouble("shares") > 0 &&
                            it.getDouble("allocatedCost") >= 0 &&
                            it.getDouble("realizedGain").isFinite()
                    },
                )
                require(sales.sumOf { it.getDouble("shares") } <= original.getDouble("shares"))
                require(sumMoney(sales.map { it.getDouble("allocatedCost") }) <= original.getDouble("netAmountPayable"))
            }
    }

    private fun validateCollections(root: JsonRecord) {
        val bonds = root.rows("purchases").associateBy { it.text("id") }
        for ((key, kind) in
            listOf(
                "purchases" to "bond",
                "holdings" to "share",
                "documents" to "document",
                "receipts" to "receipt",
            )) {
            val array = root.getJSONArray(key)
            val rows = array.objects()
            require(rows.size == array.length() && rows.size <= MAX_LOCAL_RECORDS) { "Invalid local records." }
            require(rows.map { it.text("id") }.distinct().size == rows.size) { "Duplicate local identifiers." }
            rows.forEach { row ->
                require(validId(row.text("id"), kind)) { "Account and sample records cannot enter guest storage." }
                listOf("createdAt", "updatedAt").forEach { Instant.parse(row.text(it)) }
                when (key) {
                    "purchases" -> normalizeBond(row)
                    "holdings" -> normalizeShare(row)
                    "documents" -> validateDocument(row)
                    "receipts" -> validateReceipt(row, bonds)
                }
            }
        }
    }

    private fun validateReceipt(row: JsonRecord, bonds: Map<String, JsonRecord>) {
        val bond = bonds[row.text("purchaseId")]
        require(
            bond != null && calendarDate(row.text("dueDate")) != null && row.text("currency") == bond.text("currency"),
        )
        require(row.text("method") in listOf("manual", "automatic"))
        require(row.text("received") in listOf("true", "false") && row.getDouble("amount") >= 0)
    }

    private fun validatePendingFiles(root: JsonRecord) {
        val pending = root.getJSONArray("pendingFiles")
        require(pending.length() <= MAX_PENDING_FILES)
        for (i in 0 until pending.length()) {
            val file = pending.getString(i)
            require(file.matches(localIdPattern) && root.rows("documents").none { it.text("localFileId") == file })
        }
    }

    private fun validateDocumentReferences(root: JsonRecord) {
        val docs = root.rows("documents").map { it.text("id") }.toSet()
        for (row in root.rows("purchases") + root.rows("holdings")) {
            if (!row.has("documentIds")) continue
            val refs = row.getJSONArray("documentIds")
            for (i in 0 until refs.length()) {
                require(refs.getString(i) in docs) { "Document reference not found in this workspace." }
            }
        }
    }

    fun validateDocument(ref: JsonRecord) {
        require(
            ref.text("fileName").isNotBlank() &&
                ref.text("fileName").length <= MAX_DOCUMENT_NAME_CHARACTERS &&
                ref.text("mimeType") == "application/pdf",
        )
        require(ref.text("sha256").matches(documentDigestPattern))
        require(ref.text("localFileId").matches(localIdPattern)) // Not a URL or path.
    }

    private val bondKeys =
        listOf(
            "instrumentType",
            "issuer",
            "currency",
            "market",
            "purchaseDate",
            "settlementDate",
            "bondName",
            "isin",
            "tenorYears",
            "faceValue",
            "pricePercent",
            "accruedInterestPaid",
            "feesPaid",
            "couponRate",
            "withholdingTaxRate",
            "maturityDate",
            "firstCouponDate",
            "couponDates",
            "couponFrequency",
            "scheduleConfidence",
            "broker",
            "accountReference",
            "sourceUrl",
            "status",
            "notes",
            "documentIds",
        )
    private val shareKeys =
        listOf(
            "instrumentType",
            "exchange",
            "currency",
            "status",
            "securityName",
            "ticker",
            "isin",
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
            "notes",
            "documentIds",
        )

    private fun localFields(record: JsonRecord, keys: List<String>): JsonRecord {
        // No remote document IDs, synthetic account ownership or sample IDs can be smuggled through a form.
        for (key in
            listOf(
                "ownerId",
                "accountId",
                "confirmationDocumentId",
                "issuanceDocumentId",
                "contractDocumentId",
                "statementDocumentId",
            )) {
            require(!record.has(key))
        }
        val body = Json.parseToJsonElement(record.toString()) as JsonObject
        require(body.values.all { it.toString().length <= MAX_FIELD_CHARACTERS }) { "Local field is too large." }
        return JsonRecord(JsonObject(body.filterKeys { it in keys }).toString())
    }

    fun normalizeBond(raw: JsonRecord): JsonRecord {
        val p = localFields(raw, bondKeys)
        require(p.text("bondName").isNotBlank() && p.text("currency").matches(currencyPattern))
        require(
            InvestmentStatus.fromWireOrNull(p.text("status")) in
                listOf(
                    InvestmentStatus.SUBMITTED,
                    InvestmentStatus.ACTIVE,
                    InvestmentStatus.SOLD,
                    InvestmentStatus.MATURED,
                ),
        )
        require(
            p.getDouble("faceValue") > 0 &&
                p.getDouble("pricePercent") > 0 &&
                p.getDouble("pricePercent") <= MAX_BOND_PRICE_PERCENT,
        )
        require(p.getDouble("feesPaid") >= 0 && p.getDouble("accruedInterestPaid") >= 0)
        require(calendarDate(p.text("settlementDate")) != null)
        listOf("couponRate", "withholdingTaxRate", "couponFrequency").forEach { p.getDouble(it) }
        if (p.has("couponDates")) p.getJSONArray("couponDates")
        val terms = requireNotNull(p.terms()) { "Check bond dates, rates and coupon frequency." }
        p.optJSONArray("couponDates")?.let { dates -> require(dates.length() == terms.confirmedDates.size) }
        require(p.text("scheduleConfidence") in listOf("estimated", "confirmed"))
        if (p.text("scheduleConfidence") == "confirmed") require(terms.confirmedDates.isNotEmpty())
        return p
    }

    fun normalizeShare(raw: JsonRecord): JsonRecord {
        val p = localFields(raw, shareKeys)
        require(
            p.text("securityName").isNotBlank() &&
                p.text("ticker").isNotBlank() &&
                p.text("currency").matches(currencyPattern),
        )
        require(
            InvestmentStatus.fromWireOrNull(p.text("status")) in listOf(InvestmentStatus.ACTIVE, InvestmentStatus.SOLD),
        )
        require(calendarDate(p.text("tradeDate")) != null && calendarDate(p.text("settlementDate")) != null)
        val shares = p.getDouble("shares")
        val price = p.getDouble("pricePerShare")
        require(shares > 0 && shares % 1.0 == 0.0 && price > 0)
        val fees =
            listOf("brokerageCommission", "rseTransactionFee", "csdTransactionLevy", "cmaTransactionFee").map {
                p.getDouble(it).also { value -> require(value >= 0) }
            }
        val cost = shareAcquisitionCost(shares, price, fees)
        val gross = p.checkedShareAmount("grossConsideration", cost.gross)
        val charges = p.checkedShareAmount("totalCharges", cost.fees)
        p.checkedShareAmount("netAmountPayable", sumMoney(listOf(gross, charges)))
        return p
    }

    /** Derive only absent totals; admitted broker amounts retain their original rounding differences. */
    private fun JsonRecord.checkedShareAmount(key: String, expected: Double): Double {
        val value = if (has(key)) getDouble(key) else expected
        require(value >= 0 && abs(value - expected) <= SHARE_AMOUNT_TOLERANCE) {
            "Share costs do not match quantities and fees."
        }
        put(key, value)
        return value
    }
}
