package dev.orestegabo.portfolio.investments

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

internal data class InvestmentRecapWorkspace(val key: String, val guestCreatedAt: String? = null)

internal data class InvestmentRecapArchiveView(
    val recaps: List<InvestmentYearRecap> = emptyList(),
    val lastPresentedYear: Int? = null,
    val latestNotice: InvestmentRecapNotice? = null,
    val previewNotice: InvestmentRecapNotice? = null,
)

internal data class InvestmentRecapNotice(val year: Int, val availableOn: LocalDate, val read: Boolean = false)

internal fun investmentRecapStoreName(workspace: String) = "recap-" + importPdfDigest(workspace.encodeToByteArray())

private data class InvestmentRecapHistory(
    val checkpoints: Map<LocalDate, InvestmentGoal> = emptyMap(),
    val recaps: Map<Int, InvestmentYearRecap> = emptyMap(),
    val lastPresentedYear: Int? = null,
    val latestNotice: InvestmentRecapNotice? = null,
    val previewNotice: InvestmentRecapNotice? = null,
) {
    fun view() =
        InvestmentRecapArchiveView(
            recaps.values.sortedByDescending { it.year },
            lastPresentedYear,
            latestNotice?.let { it.copy(read = it.read || (lastPresentedYear ?: Int.MIN_VALUE) >= it.year) },
            previewNotice,
        )

    fun recordRecapNotice(today: LocalDate): InvestmentRecapHistory {
        val year = recaps.keys.filter { it < today.year }.maxOrNull() ?: return this
        if (year <= (latestNotice?.year ?: Int.MIN_VALUE)) return this
        return copy(latestNotice = InvestmentRecapNotice(year, today))
    }

    fun recordGoal(today: LocalDate, goal: InvestmentGoal): InvestmentRecapHistory {
        val month = LocalDate(today.year, today.month, 1)
        val latest = checkpoints.maxByOrNull { it.key }
        if (latest != null && (latest.key > month || latest.value == goal)) return this
        return copy(checkpoints = checkpoints + (month to goal))
    }

    suspend fun closeYears(today: LocalDate, snapshot: PortfolioSnapshot): InvestmentRecapHistory {
        val previousYear = today.year - 1
        val firstYear =
            minOf(
                previousYear,
                checkpoints.keys.minOfOrNull { it.year } ?: previousYear,
                recaps.keys.minOrNull() ?: previousYear,
            )
        val saved = recaps.toMutableMap()
        val orderedGoals = checkpoints.entries.sortedByDescending { it.key }
        fun goalAt(year: Int, month: Int): InvestmentGoal? {
            val date = LocalDate(year, month, 1)
            return orderedGoals.firstOrNull { it.key <= date }?.value
        }
        for (year in firstYear..previousYear) {
            currentCoroutineContext().ensureActive()
            val existing = saved[year]
            if (existing?.purchases != null) continue
            if (existing != null) {
                // Older recaps can acquire a purchase breakdown when complete history still reconciles to the film.
                val recalculated = investmentYearRecap(snapshot, today, year, null, emptyMap())
                if (
                    recalculated != null &&
                        existing.months.zip(recalculated.months).all { (archived, current) ->
                            archived.confirmed == current.confirmed && archived.pending == current.pending
                        }
                ) {
                    saved[year] = existing.copy(purchases = recalculated.purchases)
                }
                continue
            }
            // A month's last observed choice applies until a subsequent month has a different choice.
            val monthlyTargets = buildMap {
                for (month in 1..12) {
                    val goal = goalAt(year, month)
                    if (goal?.period == InvestmentGoalPeriod.MONTHLY) put(month, goal.monthlyAmount)
                }
            }
            val recap = investmentYearRecap(snapshot, today, year, goalAt(year, 12), monthlyTargets) ?: continue
            // Legacy years with no recorded target are eligible when they have real investment activity.
            if (recap.goal != null || recap.months.any { it.invested > 0.0 } || recap.purchases?.hasActivity == true) {
                saved[year] = recap
            }
        }
        return copy(recaps = saved)
    }
}

/** Protected, account-scoped archive. Reads and updates share one writer so recording a goal cannot lose a recap. */
internal class InvestmentRecapArchive(
    private val settings: ServerSettings,
    private val dispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()

    suspend fun recordGoal(workspace: InvestmentRecapWorkspace, today: LocalDate, goal: InvestmentGoal) {
        update(workspace) { it.recordGoal(today, goal) }
    }

    suspend fun load(workspace: InvestmentRecapWorkspace): InvestmentRecapArchiveView = update(workspace) { it }

    suspend fun prepare(
        workspace: InvestmentRecapWorkspace,
        today: LocalDate,
        currentGoal: InvestmentGoal?,
        fullSnapshot: PortfolioSnapshot?,
    ): InvestmentRecapArchiveView =
        update(workspace) { history ->
            val recorded = currentGoal?.let { history.recordGoal(today, it) } ?: history
            val saved = if (fullSnapshot != null) recorded.closeYears(today, fullSnapshot) else recorded
            saved.recordRecapNotice(today)
        }

    suspend fun markPresented(workspace: InvestmentRecapWorkspace, year: Int): InvestmentRecapArchiveView =
        update(workspace) { history ->
            if (year in history.recaps && year > (history.lastPresentedYear ?: Int.MIN_VALUE))
                history.copy(lastPresentedYear = year)
            else history
        }

    suspend fun markNoticeRead(workspace: InvestmentRecapWorkspace, year: Int): InvestmentRecapArchiveView =
        update(workspace) { history ->
            val notice = history.latestNotice
            if (notice?.year == year && !notice.read) history.copy(latestNotice = notice.copy(read = true)) else history
        }

    suspend fun recordPreviewNotice(workspace: InvestmentRecapWorkspace, today: LocalDate): InvestmentRecapArchiveView =
        update(workspace) { history ->
            if (today.year <= (history.previewNotice?.year ?: Int.MIN_VALUE)) history
            else history.copy(previewNotice = InvestmentRecapNotice(today.year, today))
        }

    suspend fun markPreviewNoticeRead(workspace: InvestmentRecapWorkspace, year: Int): InvestmentRecapArchiveView =
        update(workspace) { history ->
            val notice = history.previewNotice
            if (notice?.year == year && !notice.read) history.copy(previewNotice = notice.copy(read = true))
            else history
        }

    suspend fun delete(workspaceKey: String) = mutex.withLock { settings.deleteInvestmentRecapStorage(workspaceKey) }

    private suspend fun update(
        workspace: InvestmentRecapWorkspace,
        transform: suspend (InvestmentRecapHistory) -> InvestmentRecapHistory,
    ): InvestmentRecapArchiveView = mutex.withLock {
        // Reserve the writer before dispatching so deletion cannot overtake an already queued write.
        withContext(dispatcher) {
            val storage =
                settings.investmentRecapStorage(workspace.key) ?: return@withContext InvestmentRecapArchiveView()
            val previous = read(storage, workspace)
            val updated = transform(previous)
            if (updated != previous) {
                val bytes = encode(updated, workspace).toString().encodeToByteArray()
                try {
                    storage.write(bytes)
                } finally {
                    bytes.fill(0)
                }
            }
            updated.view()
        }
    }

    private suspend fun read(
        storage: GuestSnapshotStorage,
        workspace: InvestmentRecapWorkspace,
    ): InvestmentRecapHistory {
        val bytes = storage.read() ?: return InvestmentRecapHistory()
        val root =
            try {
                JsonRecord(bytes.decodeToString())
            } finally {
                bytes.fill(0)
            }
        require(root.optInt("version") == 1)
        // Backups can replace a guest workspace without ever opening the old archive.
        if (root.text("guestCreatedAt") != workspace.guestCreatedAt.orEmpty()) return InvestmentRecapHistory()
        val checkpoints =
            root.getJSONArray("checkpoints").objects().associate { row ->
                val month = LocalDate.parse(row.text("month"))
                require(month.day == 1)
                month to readGoal(row.getJSONObject("goal"))
            }
        val recaps =
            root.getJSONArray("recaps").objects().associate { row ->
                val year = row.getString("year").toInt()
                val months = row.rows("months")
                require(months.size == 12)
                year to
                    InvestmentYearRecap(
                        year,
                        if (row.isNull("goal")) null else readGoal(row.getJSONObject("goal")),
                        months.mapIndexed { index, month ->
                            val confirmed = month.optDouble("confirmed", Double.NaN)
                            val pending = month.optDouble("pending", Double.NaN)
                            require(confirmed.isFinite() && confirmed >= 0.0 && pending.isFinite() && pending >= 0.0)
                            InvestmentRecapMonth(
                                LocalDate(year, index + 1, 1),
                                confirmed,
                                pending,
                                if (month.isNull("target")) null
                                else month.getString("target").toLong().also { require(validInvestmentTarget(it)) },
                            )
                        },
                        purchases = row.optJSONObject("purchases")?.let(::readPurchases),
                    )
            }
        val notice =
            root.optJSONObject("latestNotice")?.let { row ->
                val year = row.getString("year").toInt()
                val availableOn = LocalDate.parse(row.getString("availableOn"))
                require(year in recaps && year < availableOn.year)
                InvestmentRecapNotice(year, availableOn, row.optBoolean("read"))
            }
        val preview =
            root.optJSONObject("previewNotice")?.let { row ->
                val year = row.getString("year").toInt()
                val availableOn = LocalDate.parse(row.getString("availableOn"))
                require(year == availableOn.year)
                InvestmentRecapNotice(year, availableOn, row.optBoolean("read"))
            }
        return InvestmentRecapHistory(
            checkpoints,
            recaps,
            root.text("lastPresentedYear").toIntOrNull(),
            notice,
            preview,
        )
    }

    private fun readGoal(record: JsonRecord) =
        InvestmentGoal(
            monthlyAmount = record.getString("monthlyTarget").toLong(),
            yearlyAmount = record.getString("yearlyTarget").toLong(),
            period = InvestmentGoalPeriod.entries.first { it.key == record.text("goalPeriod") },
        )

    private fun readPurchases(record: JsonRecord): InvestmentRecapPurchases =
        InvestmentRecapPurchases(
            treasuryBondPurchases = record.getString("treasuryBondPurchases").toInt().also { require(it >= 0) },
            pendingTreasuryBondApplications =
                record.getString("pendingTreasuryBondApplications").toInt().also { require(it >= 0) },
            shareCompanies =
                record.getJSONArray("shareCompanies").objects().map { company ->
                    InvestmentRecapShareCompany(
                        ticker = company.getString("ticker"),
                        companyName = company.getString("companyName"),
                        purchaseCount = company.getString("purchaseCount").toInt().also { require(it > 0) },
                        sharesPurchased =
                            if (company.isNull("sharesPurchased")) null
                            else company.getDouble("sharesPurchased").also { require(it > 0.0) },
                    )
                },
            pendingShareOrders = record.getString("pendingShareOrders").toInt().also { require(it >= 0) },
        )

    private fun encode(history: InvestmentRecapHistory, workspace: InvestmentRecapWorkspace): JsonRecord {
        val checkpoints =
            history.checkpoints.map { (month, goal) ->
                JsonRecord().put("month", month.toString()).put("goal", goal.toRecord())
            }
        val recaps =
            history.recaps.values.map { recap ->
                JsonRecord()
                    .put("year", recap.year)
                    .put("goal", recap.goal?.toRecord())
                    .put(
                        "months",
                        JsonList(
                            recap.months.map { month ->
                                JsonRecord()
                                    .put("confirmed", month.confirmed)
                                    .put("pending", month.pending)
                                    .put("target", month.target)
                            },
                        ),
                    )
                    .put("purchases", recap.purchases?.toRecord())
            }
        return JsonRecord()
            .put("version", 1)
            .put("guestCreatedAt", workspace.guestCreatedAt.orEmpty())
            .put("checkpoints", JsonList(checkpoints))
            .put("recaps", JsonList(recaps))
            .put("lastPresentedYear", history.lastPresentedYear)
            .put("latestNotice", history.latestNotice?.toRecord())
            .put("previewNotice", history.previewNotice?.toRecord())
    }

    private fun InvestmentRecapNotice.toRecord() =
        JsonRecord().put("year", year).put("availableOn", availableOn.toString()).put("read", read)

    private fun InvestmentRecapPurchases.toRecord() =
        JsonRecord()
            .put("treasuryBondPurchases", treasuryBondPurchases)
            .put("pendingTreasuryBondApplications", pendingTreasuryBondApplications)
            .put(
                "shareCompanies",
                JsonList(
                    shareCompanies.map { company ->
                        JsonRecord()
                            .put("ticker", company.ticker)
                            .put("companyName", company.companyName)
                            .put("purchaseCount", company.purchaseCount)
                            .put("sharesPurchased", company.sharesPurchased)
                    },
                ),
            )
            .put("pendingShareOrders", pendingShareOrders)
}
