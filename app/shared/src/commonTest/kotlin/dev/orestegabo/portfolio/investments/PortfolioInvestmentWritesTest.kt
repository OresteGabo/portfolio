package dev.orestegabo.portfolio.investments

import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.fail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest

class PortfolioInvestmentWritesTest {
    private class RecordingApi(
        private val response: suspend () -> JsonRecord = { JsonRecord() },
    ) : PortfolioDataApi {
        val requests = mutableListOf<String>()

        override suspend fun request(path: String, method: String, body: JsonRecord?): JsonRecord {
            requests += "$method $path"
            return response()
        }

        override suspend fun bytes(path: String, method: String, body: JsonRecord?): ByteArray =
            error("Investment writes do not acquire documents")
    }

    @Test
    fun apiOwnershipIsResolvedForEachWriteRatherThanCapturedAtConstruction() = runTest {
        val first = RecordingApi()
        val second = RecordingApi()
        var current: PortfolioDataApi = first
        val events = mutableListOf<String>()
        val writes =
            PortfolioInvestmentWrites(
                currentApi = { current },
                reloadShareOrders = { fail("Ordinary bond writes do not reload orders") },
                refreshAfterWrite = { events += "refreshed: $it" },
            )

        writes.saveBond(JsonRecord(), null) { events += "created" }
        current = second
        writes.deleteBond("purchase-one") { events += "deleted" }

        assertEquals(listOf("POST /api/bonds/purchases"), first.requests)
        assertEquals(listOf("DELETE /api/bonds/purchases/purchase-one"), second.requests)
        assertEquals(
            listOf(
                "created",
                "refreshed: Purchase saved to your portfolio.",
                "deleted",
                "refreshed: Purchase deleted.",
            ),
            events,
        )
    }

    @Test
    fun writeCancellationPropagatesWithoutCompletionOrRefresh() = runTest {
        val cancelled = CancellationException("Synthetic write cancellation")
        val api = RecordingApi { throw cancelled }
        val writes =
            PortfolioInvestmentWrites(
                currentApi = { api },
                reloadShareOrders = { fail("Cancelled bond writes do not reload orders") },
                refreshAfterWrite = { fail("Cancelled writes do not refresh") },
            )

        val failure =
            assertFailsWith<CancellationException> {
                writes.saveBond(JsonRecord(), null) { fail("Cancelled writes do not complete") }
            }

        assertSame(cancelled, failure)
        assertEquals(listOf("POST /api/bonds/purchases"), api.requests)
    }

    @Test
    fun orderReloadFailureStopsCompletionAndRefreshAfterTheConfirmationWrite() = runTest {
        val cancelled = CancellationException("Synthetic order-reload cancellation")
        val api = RecordingApi()
        val writes =
            PortfolioInvestmentWrites(
                currentApi = { api },
                reloadShareOrders = { throw cancelled },
                refreshAfterWrite = { fail("Interrupted order reloads do not refresh") },
            )
        val purchase = JsonRecord().put("pendingOrderId", "order-one").put("pendingOrderVersion", 7)

        val failure =
            assertFailsWith<CancellationException> {
                writes.saveEquity(purchase) { fail("Interrupted order reloads do not complete") }
            }

        assertSame(cancelled, failure)
        assertEquals(listOf("POST /api/bonds/share-orders/order-one/confirm"), api.requests)
    }

    @Test
    fun refreshFailureEscapesWithoutRepeatingAnAlreadyCompletedWrite() = runTest {
        val refreshFailure = IllegalStateException("Synthetic refresh failure")
        val api = RecordingApi()
        val events = mutableListOf<String>()
        val writes =
            PortfolioInvestmentWrites(
                currentApi = { api },
                reloadShareOrders = { fail("Ordinary share writes do not reload orders") },
                refreshAfterWrite = {
                    events += "refresh"
                    throw refreshFailure
                },
            )

        val failure =
            assertFailsWith<IllegalStateException> {
                writes.saveEquity(JsonRecord()) { events += "completed" }
            }

        assertSame(refreshFailure, failure)
        assertEquals(listOf("POST /api/bonds/equities"), api.requests)
        assertEquals(listOf("completed", "refresh"), events)
    }
}
