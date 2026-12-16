package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class InvestmentRecapFilmTest {
    @Test
    fun seekingUsesTheSameGoalCutsAndOnlyConfirmedAchievementsGetAnAudioCue() {
        val november = InvestmentRecapMonth(LocalDate(2025, 11, 1), 650_000.0, 0.0, 600_000L)
        val december = InvestmentRecapMonth(LocalDate(2025, 12, 1), 480_000.0, 360_000.0, 800_000L)
        val bk = InvestmentRecapShareCompany("BOK", "BK Group", 1, 100.0)
        val im = InvestmentRecapShareCompany("IMR", "I&M Bank", 1, 200.0)
        val purchases = InvestmentRecapPurchases(1, 0, listOf(bk, im), 0)
        val film =
            InvestmentRecapFilm(InvestmentYearRecap(2025, InvestmentGoal(), listOf(november, december), purchases))
        assertEquals(38_200, film.durationMillis)
        assertEquals(RecapShot.TreasuryPurchases, film.cueAt(11_500f).shot)
        assertEquals(RecapShot.ShareSpotlight(bk), film.cueAt(15_700f).shot)
        assertEquals(RecapShot.ShareSpotlight(im), film.cueAt(17_200f).shot)
        assertEquals(RecapShot.ShareSummary, film.cueAt(18_700f).shot)
        val atFirstGoal = film.cueAt(24_100f)
        val atSecondGoal = film.cueAt(28_900f)
        val achieved = assertIs<RecapShot.Goal>(atFirstGoal.shot)
        val pending = assertIs<RecapShot.Goal>(atSecondGoal.shot)
        assertTrue(achieved.confirmedReached)
        assertTrue(pending.progress.achieved)
        assertFalse(pending.confirmedReached)
        assertEquals(listOf(24_520), film.confirmedAchievementCuesMillis)
        val lastCue = film.cueAt(film.positionAt(1f).toFloat())
        assertEquals(RecapShot.Closing, lastCue.shot)
        assertEquals(1f, lastCue.progressAt(film.durationMillis.toFloat()))
    }

    @Test
    fun footageWithoutARecordedTargetStillHasAnActivitySequenceAndNeutralSound() {
        val recap = InvestmentYearRecap(2025, null, emptyList())
        val film = InvestmentRecapFilm(recap)
        val intro = film.cueAt(0f)
        val activity = film.cueAt(4_500f)
        val results = film.cueAt(11_500f)
        assertEquals(RecapShot.Opening, intro.shot)
        assertEquals(RecapShot.Contributions, activity.shot)
        assertEquals(RecapShot.UntrackedGoals, results.shot)
        assertTrue(film.confirmedAchievementCuesMillis.isEmpty())
    }

    @Test
    fun pendingShareOrdersStillGetASummaryAndTreasuryOnlySkipsTheStockExchange() {
        val pending = InvestmentYearRecap(2025, null, emptyList(), InvestmentRecapPurchases(0, 0, emptyList(), 1))
        val treasury = pending.copy(purchases = InvestmentRecapPurchases(2, 0, emptyList(), 0))
        val pendingFilm = InvestmentRecapFilm(pending)
        val treasuryFilm = InvestmentRecapFilm(treasury)
        assertEquals(RecapShot.ShareSummary, pendingFilm.cueAt(11_500f).shot)
        assertEquals(RecapShot.UntrackedGoals, pendingFilm.cueAt(16_900f).shot)
        assertEquals(RecapShot.TreasuryPurchases, treasuryFilm.cueAt(11_500f).shot)
        assertEquals(RecapShot.UntrackedGoals, treasuryFilm.cueAt(15_700f).shot)
    }
}
