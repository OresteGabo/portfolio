package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.ApiException
import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest

/** Synthetic responses preserve the compact/legacy assembly contract independently of HTTP. */
class AccountSnapshotCompatibilityTest {
    @Test
    fun unsupportedVersionOrMissingIdentityListsDisableProbingUntilReset() = runTest {
        val unsupported =
            listOf(
                compactOverview().put("version", 2),
                JsonRecord().put("version", 1).put("recentPurchaseIds", emptyList<String>()),
            )
        for (response in unsupported) {
            val api = RecordingApi { path ->
                when (path) {
                    "/api/bonds/mobile-overview" -> response
                    "/api/bonds/purchases" -> JsonRecord().put("purchases", emptyList<JsonRecord>())
                    "/api/bonds/equities" -> JsonRecord().put("holdings", emptyList<JsonRecord>())
                    "/api/bonds/documents" -> JsonRecord().put("documents", emptyList<JsonRecord>())
                    else -> error("Unexpected endpoint: $path")
                }
            }
            val reader = AccountSnapshotReader({ api }, { PortfolioSnapshot() })

            repeat(2) { assertTrue(reader.read(false).historyComplete) }
            assertEquals(1, api.paths.count { it.endsWith("mobile-overview") })
            assertEquals(2, api.paths.count { it.endsWith("purchases") })
            assertEquals(2, api.paths.count { it.endsWith("equities") })
            reader.resetCompatibility()
            assertTrue(reader.read(false).historyComplete)
            assertEquals(2, api.paths.count { it.endsWith("mobile-overview") })
        }
    }

    @Test
    fun transientOverviewFailureDoesNotPermanentlyDisableCompactReads() = runTest {
        val unavailable = ApiException(503, "Synthetic temporary failure")
        var overviewReads = 0
        val api = RecordingApi { path ->
            when (path) {
                "/api/bonds/mobile-overview" -> {
                    overviewReads++
                    if (overviewReads == 1) throw unavailable
                    compactOverview()
                }
                "/api/bonds/purchases" -> JsonRecord().put("purchases", emptyList<JsonRecord>())
                else -> error("Unexpected endpoint: $path")
            }
        }
        val reader = AccountSnapshotReader({ api }, { PortfolioSnapshot() })

        assertSame(unavailable, assertFailsWith<ApiException> { reader.read(true) })
        assertFalse(reader.read(true).historyComplete)
        assertEquals(2, overviewReads)
        assertEquals(
            listOf("/api/bonds/mobile-overview", "/api/bonds/mobile-overview", "/api/bonds/purchases"),
            api.paths,
        )
    }

    @Test
    fun suppliedCompactTotalsAvoidHistoryFallbackAndOverviewRowsWinDuplicateIds() = runTest {
        val overview =
            compactOverview()
                .put(
                    "purchases",
                    listOf(
                        JsonRecord().put("id", "same").put("status", "active").put("source", "overview"),
                        JsonRecord().put("id", "overview-only").put("status", "active"),
                    ),
                )
                .put("recentPurchaseIds", listOf("same", "same"))
        val api = RecordingApi { path ->
            when (path) {
                "/api/bonds/mobile-overview" -> overview
                "/api/bonds/purchases" ->
                    JsonRecord()
                        .put(
                            "purchases",
                            listOf(
                                JsonRecord().put("id", "same").put("status", "submitted").put("source", "history"),
                                JsonRecord().put("id", "pending").put("status", "submitted").put("source", "first"),
                                JsonRecord().put("id", "pending").put("status", "submitted").put("source", "second"),
                                JsonRecord().put("id", "excluded").put("status", "active"),
                            ),
                        )
                "/api/bonds/documents" -> JsonRecord().put("documents", emptyList<JsonRecord>())
                else -> error("Compact totals must not request full equity history: $path")
            }
        }

        val loaded = AccountSnapshotReader({ api }, { PortfolioSnapshot() }).read(false)

        assertFalse(loaded.historyComplete)
        assertEquals(listOf("same", "overview-only", "pending"), loaded.snapshot.purchases.map { it.text("id") })
        assertEquals("overview", loaded.snapshot.purchases.first().text("source"))
        assertEquals("first", loaded.snapshot.purchases.last().text("source"))
        assertEquals(setOf("same"), loaded.snapshot.recentPurchaseIds)
        assertEquals(emptySet(), loaded.snapshot.recentHoldingIds)
        assertEquals(emptyList(), assertNotNull(loaded.snapshot.monthlyInvestmentTotals))
        assertEquals(
            listOf("/api/bonds/mobile-overview", "/api/bonds/purchases", "/api/bonds/documents"),
            api.paths,
        )
    }

    @Test
    fun missingCompactTotalsUseFullHistoryWithoutReplacingPreviewRecords() = runTest {
        val date = Today.toString()
        val overview =
            JsonRecord()
                .put("version", 1)
                .put("recentPurchaseIds", emptyList<String>())
                .put("recentHoldingIds", emptyList<String>())
                .put("purchases", listOf(JsonRecord().put("id", "preview")))
                .put("holdings", emptyList<JsonRecord>())
        val api = RecordingApi { path ->
            when (path) {
                "/api/bonds/mobile-overview" -> overview
                "/api/bonds/purchases" ->
                    JsonRecord()
                        .put(
                            "purchases",
                            listOf(
                                JsonRecord()
                                    .put("id", "full-bond")
                                    .put("status", "active")
                                    .put("currency", "RWF")
                                    .put("purchaseDate", date)
                                    .put("faceValue", 100.5),
                            ),
                        )
                "/api/bonds/equities" ->
                    JsonRecord()
                        .put(
                            "holdings",
                            listOf(
                                JsonRecord()
                                    .put("id", "full-share")
                                    .put("status", "active")
                                    .put("currency", "RWF")
                                    .put("tradeDate", date)
                                    .put("netAmountPayable", 45.25),
                            ),
                        )
                else -> error("Deferred documents must not trigger another read: $path")
            }
        }

        val loaded = AccountSnapshotReader({ api }, { PortfolioSnapshot() }).read(true)

        assertFalse(loaded.historyComplete)
        assertEquals(listOf("preview"), loaded.snapshot.purchases.map { it.text("id") })
        assertTrue(loaded.snapshot.holdings.isEmpty())
        val totals = assertNotNull(loaded.snapshot.monthlyInvestmentTotals)
        assertEquals(12, totals.size)
        assertEquals(date.take(7), totals.first().text("month"))
        assertEquals(145.75, totals.first().getDouble("confirmed"))
        assertEquals(0.0, totals.first().getDouble("pending"))
        assertEquals(
            listOf("/api/bonds/mobile-overview", "/api/bonds/purchases", "/api/bonds/equities"),
            api.paths,
        )
    }

    @Test
    fun rejectedSupplementaryPurchaseReadDoesNotBecomeAnOptionalFallback() = runTest {
        val rejected = ApiException(401, "Synthetic expired session")
        val api = RecordingApi { path ->
            when (path) {
                "/api/bonds/mobile-overview" -> compactOverview()
                "/api/bonds/purchases" -> throw rejected
                else -> error("Rejected authorization must stop assembly: $path")
            }
        }
        val reader = AccountSnapshotReader({ api }, { PortfolioSnapshot() })

        assertSame(rejected, assertFailsWith<ApiException> { reader.read(false) })
        assertEquals(listOf("/api/bonds/mobile-overview", "/api/bonds/purchases"), api.paths)
    }

    @Test
    fun cancelledSupplementaryPurchaseReadPropagatesWithoutReturningCachedData() = runTest {
        val cancelled = CancellationException("Synthetic cancellation")
        val api = RecordingApi { path ->
            when (path) {
                "/api/bonds/mobile-overview" -> compactOverview()
                "/api/bonds/purchases" -> throw cancelled
                else -> error("Cancellation must stop assembly: $path")
            }
        }
        val saved = PortfolioSnapshot(purchases = listOf(JsonRecord().put("status", "submitted")))
        val reader = AccountSnapshotReader({ api }, { saved })

        assertSame(cancelled, assertFailsWith<CancellationException> { reader.read(true) })
        assertEquals(listOf("/api/bonds/mobile-overview", "/api/bonds/purchases"), api.paths)
    }

    private fun compactOverview(): JsonRecord =
        JsonRecord()
            .put("version", 1)
            .put("recentPurchaseIds", emptyList<String>())
            .put("recentHoldingIds", emptyList<String>())
            .put("purchases", emptyList<JsonRecord>())
            .put("holdings", emptyList<JsonRecord>())
            .put("monthlyInvestmentTotals", emptyList<JsonRecord>())

    private class RecordingApi(
        private val response: suspend (String) -> JsonRecord,
    ) : PortfolioDataApi {
        val paths = mutableListOf<String>()

        override suspend fun request(path: String, method: String, body: JsonRecord?): JsonRecord {
            assertEquals("GET", method)
            paths += path
            return response(path)
        }

        override suspend fun bytes(path: String, method: String, body: JsonRecord?): ByteArray =
            error("Snapshot assembly does not fetch document bytes.")
    }
}
