package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.ApiException
import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal data class AccountSnapshotRead(
    val snapshot: PortfolioSnapshot,
    val historyComplete: Boolean,
)

private data class SnapshotInvestments(
    val purchases: List<JsonRecord>,
    val holdings: List<JsonRecord>,
)

/** Reads a complete compatible account projection; the caller owns locks, cache age and publication. */
internal class AccountSnapshotReader(
    private val currentApi: () -> PortfolioDataApi,
    private val currentPortfolio: () -> PortfolioSnapshot,
) {
    private val api
        get() = currentApi()

    private val portfolio
        get() = currentPortfolio()

    private var compactOverviewSupported: Boolean? = null

    suspend fun purchase(id: String): JsonRecord = api.request("/api/bonds/purchases/$id")

    suspend fun statementItem(id: String): JsonRecord? =
        api.request("/api/bonds/statement-items").rows("items").firstOrNull { it.text("id") == id }

    fun resetCompatibility() {
        compactOverviewSupported = null
    }

    suspend fun read(deferSupplementary: Boolean): AccountSnapshotRead {
        val overview = readCompactOverview()
        val investments = readInvestments(overview)
        val allPurchases = readPurchasesForPendingBonds(overview, investments.purchases)
        val pendingBonds =
            (allPurchases ?: portfolio.purchases).filter {
                InvestmentStatus.fromWireOrNull(it.text("status")) == InvestmentStatus.SUBMITTED
            }
        val documents =
            if (deferSupplementary) {
                portfolio.documents
            } else {
                api.request("/api/bonds/documents").rows("documents")
            }
        val monthlyTotals = readMonthlyTotals(overview, allPurchases)

        val snapshot =
            PortfolioSnapshot(
                // A compact row wins if its ID also appears in the complete pending-bond source.
                purchases = (investments.purchases + pendingBonds).distinctBy { it.text("id") },
                holdings = investments.holdings,
                // A parallel document request may finish while contribution totals are loading.
                // Re-read deferred documents at assembly instead of restoring an earlier list.
                documents = if (deferSupplementary) portfolio.documents else documents,
                recentPurchaseIds = overview.recentIds("recentPurchaseIds"),
                recentHoldingIds = overview.recentIds("recentHoldingIds"),
                monthlyInvestmentTotals = monthlyTotals,
            )
        return AccountSnapshotRead(snapshot, historyComplete = overview == null)
    }

    private suspend fun readCompactOverview(): JsonRecord? {
        if (compactOverviewSupported == false) return null
        return try {
            val response = api.request("/api/bonds/mobile-overview")
            if (
                response.optInt("version") == 1 && response.has("recentPurchaseIds") && response.has("recentHoldingIds")
            ) {
                compactOverviewSupported = true
                response
            } else {
                compactOverviewSupported = false
                null
            }
        } catch (failure: ApiException) {
            if (failure.status != 404 && failure.status != 405) throw failure
            compactOverviewSupported = false
            null
        }
    }

    private suspend fun readInvestments(overview: JsonRecord?): SnapshotInvestments {
        if (overview != null) {
            return SnapshotInvestments(overview.rows("purchases"), overview.rows("holdings"))
        }
        return coroutineScope {
            val bonds = async { api.request("/api/bonds/purchases").rows("purchases") }
            val shares = async { api.request("/api/bonds/equities").rows("holdings") }
            SnapshotInvestments(bonds.await(), shares.await())
        }
    }

    /** Compact previews may omit pending bonds, whose estimates must remain in portfolio totals. */
    private suspend fun readPurchasesForPendingBonds(
        overview: JsonRecord?,
        purchases: List<JsonRecord>,
    ): List<JsonRecord>? {
        if (overview == null) return purchases
        return try {
            api.request("/api/bonds/purchases").rows("purchases")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (failure is ApiException && failure.status == 401) throw failure
            null
        }
    }

    private suspend fun readMonthlyTotals(
        overview: JsonRecord?,
        allPurchases: List<JsonRecord>?,
    ): List<JsonRecord>? {
        overview?.optJSONArray("monthlyInvestmentTotals")?.objects()?.let {
            return it
        }
        if (overview == null) return null
        return try {
            // Old compact responses omit contribution totals. Derive their rolling summary
            // from complete source records, then discard those records instead of expanding the preview.
            monthlyGoalTotalsFromHistory(
                requireNotNull(allPurchases),
                api.request("/api/bonds/equities").rows("holdings"),
                Today,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            if (failure is ApiException && failure.status == 401) throw failure
            // An unavailable secondary summary must not hide the rest of the portfolio.
            null
        }
    }

    private fun JsonRecord?.recentIds(key: String): Set<String>? =
        this?.optJSONArray(key)?.let { rows ->
            (0 until rows.length()).map { rows.getString(it) }.toSet()
        }
}
