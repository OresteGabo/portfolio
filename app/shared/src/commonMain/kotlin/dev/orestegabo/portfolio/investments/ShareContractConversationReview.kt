package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight

/** Review is explicit for both estimates and corrections; similar trades never merge automatically. */
@Composable
internal fun ShareContractConversationReview(
    model: PortfolioModel,
    review: JsonRecord,
    entry: ImportReceipt,
    done: () -> Unit,
) {
    val parsed = runCatching { importedPurchaseInput(review) }
    val body = parsed.getOrNull()
    if (body == null) {
        AppText(
            userErrorMessage(parsed.exceptionOrNull(), "Could not read this PDF."),
            color = MaterialTheme.colorScheme.error,
        )
        return
    }
    val pending = matchingPendingShareOrders(review, model.shareOrders)
    val existing = shareContractCorrectionCandidates(body, model.holdings)
    val knownReference = existing.any { sameShareContractReference(it, body) }
    var selection by rememberSaveable(entry.id) { mutableStateOf<String?>(null) }
    // Freeze the reviewed snapshot. A refresh must not silently approve newer saved details.
    var expectedJson by rememberSaveable(entry.id) { mutableStateOf("") }
    val expected = expectedJson.takeIf(String::isNotBlank)?.let(::JsonRecord)
    FinancialText(body.text("securityName"), fontWeight = FontWeight.Bold)
    Fact("Shares", body.text("shares"))
    Fact("Price", money(body.optDouble("pricePerShare"), "RWF"))
    Fact("Cost", money(body.optDouble("netAmountPayable"), "RWF"))
    Fact("Trade date", displayDate(body.text("tradeDate")))
    if (review.optBoolean("usedOcr"))
        AppText(
            "Text recognition used. Check the figures against your PDF.",
            style = MaterialTheme.typography.bodySmall,
        )
    if (pending.isNotEmpty()) {
        AppText("Is this your pending purchase?", fontWeight = FontWeight.SemiBold)
        AppText(
            "Choose the order this contract completes. The actual price and date may differ from your estimate.",
            style = MaterialTheme.typography.bodySmall,
        )
        pending.forEach { order ->
            PendingShareImportChoice(
                selection == "pending:${order.text("id")}",
                !model.busy,
                {
                    selection = "pending:${order.text("id")}"
                    expectedJson = ""
                },
            ) {
                FinancialText(
                    "${order.text("ticker")} · ${formatNumber(order.optDouble("shares"))} ${localized("shares")}",
                )
                FinancialText(
                    "${money(order.optDouble("pricePerShare"), "RWF")} · ${displayDate(order.text("requestDate"))}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
    if (existing.isNotEmpty()) {
        AppText("Update an existing purchase", fontWeight = FontWeight.SemiBold)
        AppText(
            "For a corrected contract, choose the original purchase. It will be updated and counted once.",
            style = MaterialTheme.typography.bodySmall,
        )
        existing.forEach { saved ->
            PendingShareImportChoice(
                selection == "existing:${saved.text("id")}",
                !model.busy,
                {
                    selection = "existing:${saved.text("id")}"
                    expectedJson = saved.toString()
                },
            ) {
                FinancialText(
                    "${formatNumber(saved.optDouble("shares"))} ${localized("shares")} · ${displayDate(saved.text("tradeDate"))}",
                )
                FinancialText(
                    "${saved.text("contractNote")} · ${money(saved.optDouble("netAmountPayable"), "RWF")}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
    val mustChoose = pending.isNotEmpty() || existing.isNotEmpty()
    if (mustChoose && !knownReference)
        PendingShareImportChoice(
            selection == "new",
            !model.busy,
            {
                selection = "new"
                expectedJson = ""
            },
        ) {
            AppText("This is a separate purchase")
        }
    if (expected != null) {
        val changes = shareContractChangedFields(expected, body)
        AppText("Review changes", fontWeight = FontWeight.SemiBold)
        changes.forEach { field ->
            Fact(
                shareContractFieldLabel(field),
                "${shareContractFieldValue(expected, field)} → ${shareContractFieldValue(body, field)}",
            )
        }
        if (changes.isEmpty())
            AppText(
                "The purchase details match. This attaches the selected contract.",
                style = MaterialTheme.typography.bodySmall,
            )
        AppText(
            "The previous PDF stays in Library. Purchases with recorded transactions cannot be corrected here.",
            style = MaterialTheme.typography.bodySmall,
        )
    } else if (knownReference && selection == null) {
        AppText(
            "This contract reference is already saved. Select the purchase to review it.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    Button(
        enabled = !model.busy && (!mustChoose || selection != null),
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            val pendingOrderId = selection?.takeIf { it.startsWith("pending:") }?.removePrefix("pending:")
            when {
                expected != null -> model.correctImportedSharePurchase(review, body, expected, done)
                pendingOrderId != null -> model.confirmImportedShareOrder(review, pendingOrderId, done)
                else -> model.saveSeparateImportedSharePurchase(review, body, done)
            }
        },
    ) {
        AppText(
            when {
                expected != null -> "Update existing purchase"
                selection?.startsWith("pending:") == true -> "Save PDF and confirm purchase"
                entry.state == ImportState.FAILED -> "Retry save"
                else -> "Save purchase and PDF"
            },
        )
    }
}

private fun shareContractFieldValue(value: JsonRecord, field: String): String =
    when {
        field == "shares" -> if (value.has(field)) formatNumber(value.optDouble(field)) else "—"
        field in shareContractNumberFields -> if (value.has(field)) money(value.optDouble(field), "RWF") else "—"
        field in listOf("tradeDate", "settlementDate") ->
            value.text(field).takeIf(String::isNotBlank)?.let(::displayDate) ?: "—"
        else -> value.text(field).ifBlank { "—" }
    }

private fun shareContractFieldLabel(field: String): String =
    when (field) {
        "isin" -> "ISIN"
        "ticker" -> "Ticker"
        "currency" -> "Currency"
        "exchange" -> "Exchange"
        "securityName" -> "Security"
        "tradeDate" -> "Trade date"
        "settlementDate" -> "Settlement"
        "broker" -> "Broker"
        "contractNote" -> "Contract reference"
        "cdsAccountNo" -> "CDS account"
        "cdsReference" -> "CDS reference"
        "tradeReportId" -> "Trade report"
        "shares" -> "Shares"
        "pricePerShare" -> "Price"
        "grossConsideration" -> "Gross consideration"
        "brokerageCommission" -> "Brokerage commission"
        "rseTransactionFee" -> "RSE transaction fee"
        "csdTransactionLevy" -> "CSD transaction levy"
        "cmaTransactionFee" -> "CMA transaction fee"
        "totalCharges" -> "Total charges"
        "netAmountPayable" -> "Cost"
        else -> field
    }
