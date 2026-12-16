package dev.orestegabo.portfolio.investments

import kotlin.math.roundToInt

private const val SHARE_SPOTLIGHT_MILLIS = 1_500
private const val SHARE_SPOTLIGHT_BUDGET_MILLIS = 24_000

internal sealed interface RecapShot {
    data object Opening : RecapShot

    data object Contributions : RecapShot

    data object TreasuryPurchases : RecapShot

    data class ShareSpotlight(val company: InvestmentRecapShareCompany) : RecapShot

    data object ShareSummary : RecapShot

    data class Goal(val progress: MonthlyInvestmentProgress, val yearly: Boolean) : RecapShot {
        val confirmedReached: Boolean
            get() = progress.confirmed >= progress.target
    }

    data object UntrackedGoals : RecapShot

    data object Closing : RecapShot
}

internal data class RecapCue(val shot: RecapShot, val startMillis: Int, val durationMillis: Int) {
    val endMillis: Int
        get() = startMillis + durationMillis

    fun progressAt(positionMillis: Float): Float = ((positionMillis - startMillis) / durationMillis).coerceIn(0f, 1f)
}

/** Editing decisions only. Contribution amounts and whether a target was reached come from the saved recap. */
internal class InvestmentRecapFilm(recap: InvestmentYearRecap) {
    val goals: List<RecapShot.Goal> = buildList {
        recap.annualProgress?.let { add(RecapShot.Goal(it, yearly = true)) }
        recap.months.forEach { month ->
            val target = month.target ?: return@forEach
            add(
                RecapShot.Goal(
                    MonthlyInvestmentProgress(month.date, target, month.confirmed, month.pending),
                    yearly = false,
                ),
            )
        }
    }

    private val cues: List<RecapCue> = buildList {
        fun shot(shot: RecapShot, milliseconds: Int) {
            add(RecapCue(shot, lastOrNull()?.endMillis ?: 0, milliseconds))
        }
        shot(RecapShot.Opening, 4_500)
        shot(RecapShot.Contributions, 7_000)
        recap.purchases?.let { purchases ->
            if (purchases.hasTreasuryActivity) shot(RecapShot.TreasuryPurchases, 4_200)
            if (purchases.hasShareActivity) {
                // A long company list still leaves room for the rest of the film in the soundtrack.
                val spotlightMillis =
                    (SHARE_SPOTLIGHT_BUDGET_MILLIS / purchases.shareCompanies.size.coerceAtLeast(1)).coerceIn(
                        1,
                        SHARE_SPOTLIGHT_MILLIS,
                    )
                purchases.shareCompanies.forEach { shot(RecapShot.ShareSpotlight(it), spotlightMillis) }
                shot(RecapShot.ShareSummary, 5_400)
            }
        }
        if (goals.isEmpty()) shot(RecapShot.UntrackedGoals, 4_800) else goals.forEach { shot(it, 4_800) }
        shot(RecapShot.Closing, 4_500)
    }

    val durationMillis: Int = cues.last().endMillis
    val confirmedAchievementCuesMillis: List<Int> =
        cues.filter { (it.shot as? RecapShot.Goal)?.confirmedReached == true }.map { it.startMillis + 420 }

    fun cueAt(positionMillis: Float): RecapCue = cues.firstOrNull { positionMillis < it.endMillis } ?: cues.last()

    fun positionAt(fraction: Float): Int = (durationMillis * fraction.coerceIn(0f, 1f)).roundToInt()
}
