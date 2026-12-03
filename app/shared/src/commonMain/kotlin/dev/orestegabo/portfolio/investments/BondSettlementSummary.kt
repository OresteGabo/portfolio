package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** An application quotation is an estimate, never a record of payment or allocation. */
@Composable
internal fun BondSettlementSummary(estimate: JsonRecord) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Fact("Clean purchase cost", money(estimate.getDouble("cleanConsideration"), "RWF"))
        Fact(
            "Estimated accrued interest",
            estimate.optDouble("accruedInterest", Double.NaN).takeIf(Double::isFinite)?.let { money(it, "RWF") }
                ?: localized("Not published"),
        )
        if (estimate.optDouble("fees") > 0) Fact("Fees", money(estimate.getDouble("fees"), "RWF"))
        HorizontalDivider()
        Fact(
            "Estimated amount payable",
            estimate.optDouble("cashCost", Double.NaN).takeIf(Double::isFinite)?.let { "≈ ${money(it, "RWF")}" }
                ?: localized("Awaiting settlement terms"),
        )
        AppText(
            if (estimate.optBoolean("cleanPriceEstimated"))
                "Clean price is provisional. Final price and fees may differ."
            else "Final allocation and fees still require confirmation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun BondApplicationPriceTerms(terms: JsonRecord) {
    fun quotation(key: String) = terms.text(key).let { if (AppLanguage.code == "fr") it.replace('.', ',') else it }
    if (terms.has("accruedInterestPer100"))
        Fact("Accrued interest per RWF 100", "RWF ${quotation("accruedInterestPer100")}")
    if (terms.has("cleanPricePercent")) Fact("Clean price per RWF 100", "RWF ${quotation("cleanPricePercent")}")
}
