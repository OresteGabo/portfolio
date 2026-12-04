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
    Fact("Price", money(body.optDouble("pricePerShare"), SupportedCurrency.RWF.code))
    Fact("Cost", money(body.optDouble("netAmountPayable"), SupportedCurrency.RWF.code))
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
                    "${money(order.optDouble("pricePerShare"), SupportedCurrency.RWF.code)} · ${displayDate(order.text("requestDate"))}",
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
                    "${saved.text("contractNote")} · ${money(saved.optDouble("netAmountPayable"), SupportedCurrency.RWF.code)}",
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

private fun shareContractFieldValue(value: JsonRecord, field: ShareContractField): String {
    val key = field.wireName
    return when (field.valueKind) {
        ShareContractValueKind.QUANTITY -> if (value.has(key)) formatNumber(value.optDouble(key)) else "—"
        ShareContractValueKind.MONEY ->
            if (value.has(key)) money(value.optDouble(key), SupportedCurrency.RWF.code) else "—"
        ShareContractValueKind.DATE -> value.text(key).takeIf(String::isNotBlank)?.let(::displayDate) ?: "—"
        ShareContractValueKind.TEXT -> value.text(key).ifBlank { "—" }
    }
}

private fun shareContractFieldLabel(field: ShareContractField): String =
    when (field) {
        ShareContractField.ISIN -> "ISIN"
        ShareContractField.TICKER -> "Ticker"
        ShareContractField.CURRENCY -> "Currency"
        ShareContractField.EXCHANGE -> "Exchange"
        ShareContractField.SECURITY_NAME -> "Security"
        ShareContractField.TRADE_DATE -> "Trade date"
        ShareContractField.SETTLEMENT_DATE -> "Settlement"
        ShareContractField.BROKER -> "Broker"
        ShareContractField.CONTRACT_NOTE -> "Contract reference"
        ShareContractField.CDS_ACCOUNT -> "CDS account"
        ShareContractField.CDS_REFERENCE -> "CDS reference"
        ShareContractField.TRADE_REPORT -> "Trade report"
        ShareContractField.SHARES -> "Shares"
        ShareContractField.PRICE_PER_SHARE -> "Price"
        ShareContractField.GROSS_CONSIDERATION -> "Gross consideration"
        ShareContractField.BROKERAGE_COMMISSION -> "Brokerage commission"
        ShareContractField.RSE_FEE -> "RSE transaction fee"
        ShareContractField.CSD_LEVY -> "CSD transaction levy"
        ShareContractField.CMA_FEE -> "CMA transaction fee"
        ShareContractField.TOTAL_CHARGES -> "Total charges"
        ShareContractField.NET_PAYABLE -> "Cost"
    }
