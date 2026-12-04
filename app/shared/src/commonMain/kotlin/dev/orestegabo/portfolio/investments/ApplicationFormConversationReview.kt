package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight

internal fun applicationFormIssue(review: JsonRecord, calendar: List<JsonRecord>): JsonRecord? {
    if (review.documentKind != InvestmentDocumentKind.BOND_APPLICATION) return null
    val fields = review.optJSONObject("fields") ?: return null
    return calendar.singleOrNull {
        it.text("closingBookDate") == fields.text("issuanceDate") &&
            it.text("settlementDate") == fields.text("settlementDate") &&
            it.text("maturityDate") == fields.text("maturityDate") &&
            it.optInt("tenorYears") == fields.optInt("tenorYears")
    }
}

@Composable
internal fun ApplicationFormConversationReview(
    model: PortfolioModel,
    review: JsonRecord,
    entry: ImportReceipt,
    done: () -> Unit,
) {
    val fields = review.getJSONObject("fields")
    val issue = applicationFormIssue(review, model.calendar)
    AppText("Bond application form", fontWeight = FontWeight.SemiBold)
    AppText(
        "This is an application form, not a purchase confirmation. Saving it does not add an investment.",
        style = MaterialTheme.typography.bodySmall,
    )
    Fact("Bond", fields.text("bondName"))
    Fact("Auction date", displayDate(fields.text("issuanceDate")))
    Fact("Settlement", displayDate(fields.text("settlementDate")))
    Fact("Maturity", displayDate(fields.text("maturityDate")))
    BondApplicationPriceTerms(fields)
    if (!mayUploadBondApplication(model.user)) {
        AppText("Only the owner can upload bond application forms.")
        return
    }
    if (issue == null) {
        AppText("This form does not match a published calendar issuance.", color = MaterialTheme.colorScheme.error)
        return
    }
    if (!bondApplicationUploadAllowed(issue, Today)) {
        AppText("Application form uploads are unavailable for this issuance.")
        return
    }
    var confirmed by rememberSaveable(entry.id) { mutableStateOf(false) }
    Row(
        Modifier.toggleable(
            value = confirmed,
            enabled = !model.busy,
            role = Role.Checkbox,
            onValueChange = { confirmed = it },
        ),
    ) {
        Checkbox(checked = confirmed, onCheckedChange = null, enabled = !model.busy)
        AppText(
            "Confirm this is a blank form with no personal details.",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    AppText("One shared copy will be available to all users.", style = MaterialTheme.typography.bodySmall)
    Button(
        onClick = { model.saveImportedApplicationForm(review, confirmed, done) },
        enabled = confirmed && !model.busy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        AppText("Publish shared form")
    }
}
