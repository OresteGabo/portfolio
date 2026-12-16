package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class InvestmentRecapArchiveTest {
    @Test
    fun recordsMonthSpecificGoalsAndFreezesResultsAcrossReopenAndNewYearEdits() = runTest {
        val settings = Settings()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val archive = InvestmentRecapArchive(settings, dispatcher)
        val workspace = InvestmentRecapWorkspace("account-a")
        val firstGoal = InvestmentGoal(monthlyAmount = 100_000)
        val changedGoal = firstGoal.copy(monthlyAmount = 200_000)
        archive.recordGoal(workspace, LocalDate(2025, 2, 4), firstGoal)
        archive.recordGoal(workspace, LocalDate(2025, 6, 20), changedGoal)

        val original = purchases(2025, 2, 150_000)
        val beforeNewYear = archive.prepare(workspace, LocalDate(2025, 12, 31), changedGoal, original)
        assertTrue(beforeNewYear.recaps.isEmpty())
        val closedArchive = archive.prepare(workspace, LocalDate(2026, 1, 1), changedGoal, original)
        val closed = closedArchive.recaps.single()
        val months = closed.months
        assertEquals(2025, closed.year)
        assertNull(months[0].target)
        assertEquals(100_000L, months[1].target)
        assertTrue(months[1].confirmedReached)
        assertEquals(200_000L, months[5].target)
        assertFalse(months[5].reached)
        val presentation = archive.markPresented(workspace, 2025)
        assertEquals(2025, presentation.lastPresentedYear)

        val reopened = InvestmentRecapArchive(settings, dispatcher)
        val replay =
            reopened.prepare(
                workspace,
                LocalDate(2026, 1, 15),
                changedGoal.copy(period = InvestmentGoalPeriod.YEARLY, yearlyAmount = 3_000_000L),
                purchases(2025, 2, 900_000),
            )
        assertEquals(closed, replay.recaps.single())
        assertEquals(2025, replay.lastPresentedYear)
        val offlineReplay = reopened.prepare(workspace, LocalDate(2026, 1, 15), null, null)
        assertEquals(closed, offlineReplay.recaps.single())
    }

    @Test
    fun legacyRecapDoesNotBorrowTodaysGoalAndEachWorkspaceHasItsOwnArchive() = runTest {
        val settings = Settings()
        val archive = InvestmentRecapArchive(settings, StandardTestDispatcher(testScheduler))
        val today = LocalDate(2026, 2, 3)
        val current = InvestmentGoal(period = InvestmentGoalPeriod.YEARLY)
        val guest = InvestmentRecapWorkspace("guest", "2025-01-02T00:00:00Z")
        val overview = purchases(2025, 8, 390_000)

        val beforeHistory = archive.prepare(guest, today, current, null)
        assertTrue(beforeHistory.recaps.isEmpty())
        val legacyArchive = archive.prepare(guest, today, current, overview)
        val legacy = legacyArchive.recaps.single()
        assertEquals(390_000.0, legacy.confirmed)
        assertNull(legacy.goal)
        assertTrue(legacy.months.all { it.target == null })

        val anotherGuest = guest.copy(guestCreatedAt = "2026-02-01T00:00:00Z")
        val anotherGuestArchive = archive.prepare(anotherGuest, today, current, PortfolioSnapshot())
        val signedInArchive = archive.prepare(InvestmentRecapWorkspace("account-a"), today, current, null)
        assertTrue(anotherGuestArchive.recaps.isEmpty())
        assertTrue(signedInArchive.recaps.isEmpty())

        archive.delete(guest.key)
        val deletedArchive = archive.prepare(guest, today, null, null)
        assertTrue(deletedArchive.recaps.isEmpty())
    }

    @Test
    fun olderRecapsGainPurchaseDetailsOnlyWhenCompleteHistoryMatchesTheirSavedTotals() = runTest {
        val settings = Settings()
        val archive = InvestmentRecapArchive(settings, StandardTestDispatcher(testScheduler))
        val workspace = InvestmentRecapWorkspace("account-a")
        val today = LocalDate(2026, 1, 15)
        val legacyMonths =
            (1..12).map { month ->
                JsonRecord().put("confirmed", if (month == 8) 390_000 else 0).put("pending", 0)
            }
        settings
            .investmentRecapStorage(workspace.key)
            .write(
                JsonRecord()
                    .put("version", 1)
                    .put("checkpoints", JsonList())
                    .put(
                        "recaps",
                        JsonList(listOf(JsonRecord().put("year", 2025).put("months", JsonList(legacyMonths)))),
                    )
                    .put("lastPresentedYear", 2025)
                    .toString()
                    .encodeToByteArray(),
            )

        val original = archive.prepare(workspace, today, null, null).recaps.single()
        assertNull(original.purchases)
        val editedHistory = purchases(2025, 8, 400_000)
        assertEquals(original, archive.prepare(workspace, today, null, editedHistory).recaps.single())
        val matching = purchases(2025, 8, 390_000)
        val enriched = archive.prepare(workspace, today, null, matching).recaps.single()
        assertEquals(original, enriched.copy(purchases = null))
        val company = requireNotNull(enriched.purchases).shareCompanies.single()
        assertEquals("BOK", company.ticker)
        assertEquals(1, company.purchaseCount)
        assertEquals(1_500.0, company.sharesPurchased)

        val reopened = InvestmentRecapArchive(settings, StandardTestDispatcher(testScheduler))
        val offline = reopened.prepare(workspace, today, null, null)
        assertEquals(enriched, offline.recaps.single())
        assertEquals(2025, offline.lastPresentedYear)
        assertEquals(enriched, reopened.prepare(workspace, today, null, editedHistory).recaps.single())
    }

    @Test
    fun recapNoticeIsCreatedAfterYearEndAndItsReadStateIsWorkspaceScoped() = runTest {
        val settings = Settings()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val archive = InvestmentRecapArchive(settings, dispatcher)
        val account = InvestmentRecapWorkspace("account-a")
        val another = InvestmentRecapWorkspace("account-b")
        val history = purchases(2025, 6, 250_000)

        assertNull(archive.prepare(account, LocalDate(2025, 12, 31), null, history).latestNotice)
        val available = LocalDate(2026, 1, 2)
        val notice = InvestmentRecapNotice(2025, available)
        assertEquals(notice, archive.prepare(account, available, null, history).latestNotice)
        val sameYear = LocalDate(2026, 2, 1)
        assertEquals(notice, archive.prepare(account, sameYear, null, history).latestNotice)
        assertEquals(notice, archive.markNoticeRead(account, 2024).latestNotice)

        val read = archive.markNoticeRead(account, 2025)
        assertEquals(notice.copy(read = true), read.latestNotice)
        assertNull(read.lastPresentedYear)
        val reopened = InvestmentRecapArchive(settings, dispatcher)
        assertEquals(read, reopened.prepare(account, sameYear, null, null))
        assertEquals(
            InvestmentRecapNotice(2025, sameYear),
            reopened.prepare(another, sameYear, null, history).latestNotice,
        )
        val presented = reopened.markPresented(another, 2025)
        assertEquals(2025, presented.lastPresentedYear)
        assertTrue(presented.latestNotice?.read == true)
    }

    @Test
    fun previewNoticeIsSavedOnRequestAndHasIndependentReadState() = runTest {
        val settings = Settings()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val archive = InvestmentRecapArchive(settings, dispatcher)
        val account = InvestmentRecapWorkspace("account-a")
        val another = InvestmentRecapWorkspace("account-b")
        val requestedOn = LocalDate(2026, 2, 1)
        val nextDay = LocalDate(2026, 2, 2)
        val original = archive.prepare(account, requestedOn, null, purchases(2025, 6, 250_000))
        assertNull(original.previewNotice)
        val preview = InvestmentRecapNotice(2026, requestedOn)
        assertEquals(original.copy(previewNotice = preview), archive.recordPreviewNotice(account, requestedOn))
        assertEquals(preview, archive.markPreviewNoticeRead(account, 2025).previewNotice)

        val read = original.copy(previewNotice = preview.copy(read = true))
        assertEquals(read, archive.markPreviewNoticeRead(account, 2026))
        assertEquals(read, archive.recordPreviewNotice(account, nextDay))
        val reopened = InvestmentRecapArchive(settings, dispatcher)
        assertEquals(read, reopened.load(account))
        assertNull(reopened.load(another).previewNotice)
    }

    @Test
    fun deletionWaitsForAnAlreadyQueuedGoalWrite() = runTest {
        val archive = InvestmentRecapArchive(Settings(), StandardTestDispatcher(testScheduler))
        val workspace = InvestmentRecapWorkspace("account-a")
        val goalWrite =
            launch(start = CoroutineStart.UNDISPATCHED) {
                archive.recordGoal(workspace, LocalDate(2025, 12, 31), InvestmentGoal())
            }
        val deletion = launch(start = CoroutineStart.UNDISPATCHED) { archive.delete(workspace.key) }
        goalWrite.join()
        deletion.join()
        val view = archive.prepare(workspace, LocalDate(2026, 1, 1), null, PortfolioSnapshot())
        assertTrue(view.recaps.isEmpty())
    }

    private fun purchases(year: Int, month: Int, cost: Long): PortfolioSnapshot =
        PortfolioSnapshot(
            holdings =
                listOf(
                    JsonRecord()
                        .put("id", "synthetic-share")
                        .put("tradeDate", LocalDate(year, month, 5).toString())
                        .put("currency", "RWF")
                        .put("status", "active")
                        .put("exchange", "RSE")
                        .put("ticker", "BOK")
                        .put("securityName", "BK Group")
                        .put("shares", 1_500)
                        .put("netAmountPayable", cost),
                ),
        )

    private class Settings : ServerSettings {
        private val files = mutableMapOf<String, MemoryFile>()

        override fun readOrigin(): String? = null

        override fun writeOrigin(origin: String) = Unit

        override fun investmentRecapStorage(workspace: String): GuestSnapshotStorage =
            files.getOrPut(workspace) { MemoryFile() }

        override suspend fun deleteInvestmentRecapStorage(workspace: String) {
            files.remove(workspace)
        }
    }

    private class MemoryFile : GuestSnapshotStorage {
        private var contents: ByteArray? = null

        override suspend fun read(): ByteArray? = contents?.copyOf()

        override suspend fun write(bytes: ByteArray) {
            contents = bytes.copyOf()
        }
    }
}
