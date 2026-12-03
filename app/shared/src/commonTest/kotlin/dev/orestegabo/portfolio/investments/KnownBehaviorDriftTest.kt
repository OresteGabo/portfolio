@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

/** Characterizations of review findings, not approval of these recovery/message policies. */
class KnownBehaviorDriftTest {
    private val origin = "https://cache-contract.example.test"
    private val accountId = "synthetic-account"
    private val email = "synthetic@example.test"

    private class CacheStore : ProtectedAccountPortfolio {
        var bytes: ByteArray? = null

        override suspend fun readAccountPortfolio(origin: String): ByteArray? = bytes?.copyOf()

        override suspend fun writeAccountPortfolio(origin: String, bytes: ByteArray) {
            this.bytes = bytes.copyOf()
        }

        override fun deleteAccountPortfolio(origin: String) {
            bytes = null
        }
    }

    private fun savedSnapshot(): JsonRecord =
        JsonRecord()
            .put("version", 1)
            .put("origin", origin)
            .put("user", JsonRecord().put("id", accountId).put("email", email))
            .put("savedAt", "2026-01-01T00:00:00Z")
            .put("historyComplete", true)
            .put("ledgerAvailable", true)
            .put("couponTrackingAvailable", true)
            .put("ledger", JsonList())
            .put("receipts", JsonList())
            .put(
                "portfolio",
                JsonRecord()
                    .put("purchases", listOf(JsonRecord().put("id", "synthetic-bond").put("faceValue", 1234.56)))
                    .put("holdings", JsonList())
                    .put("documents", JsonList())
                    .put("shareOrders", JsonList())
                    .put("couponReferences", JsonList()),
            )

    private fun quotes(publishedAt: String): JsonRecord =
        JsonRecord()
            .put("source", JsonRecord().put("publishedAt", publishedAt))
            .put("quotes", listOf(JsonRecord().put("ticker", "BOK").put("closing", 720)))

    @Test
    fun knownDriftInvalidOptionalQuotesCurrentlyRejectAnOtherwiseReadableSavedPortfolio() = runTest {
        val store = CacheStore()
        val cache = AccountPortfolioCache(store, StandardTestDispatcher(testScheduler))
        val signIn = JsonRecord().put("accountId", accountId).put("email", email)
        val valid = savedSnapshot()
        store.bytes = valid.toString().encodeToByteArray()
        val original = assertNotNull(cache.read(origin, signIn))
        assertEquals(1234.56, original.snapshot.purchases.single().getDouble("faceValue"))

        // Fixed malformed/far-future dates avoid dependence on a market board or live account.
        // Only optional quotes change; current recovery still discards the entire saved snapshot.
        for (publishedAt in listOf("not-a-date", "9999-12-31")) {
            val withInvalidQuotes = JsonRecord(valid.toString()).put("quotes", quotes(publishedAt))
            store.bytes = withInvalidQuotes.toString().encodeToByteArray()
            assertNull(cache.read(origin, signIn), publishedAt)
        }

        store.bytes = valid.toString().encodeToByteArray()
        assertEquals(
            "synthetic-bond",
            assertNotNull(cache.read(origin, signIn)).snapshot.purchases.single().text("id"),
        )
    }

    @Test
    fun knownDriftCurrentEnginePdfMessageIsNotApprovedAndUsesTheRequestedSafeFallback() = runTest {
        // A text-only double exercises the engine/error boundary, not native PDF acquisition.
        val engine = KotlinInvestmentEngine { _, _ -> "SYNTHETIC UNKNOWN DOCUMENT" to false }
        try {
            val failure =
                assertFailsWith<IllegalStateException> {
                    engine.run("pdf", pdf = byteArrayOf(1))
                }
            assertEquals(
                "Could not recognize this PDF. Use a BNR application form or result, share purchase contract or BK Capital statement.",
                failure.message,
            )
            assertEquals(GENERAL_ERROR_MESSAGE, safeErrorMessage(failure.message))
            assertEquals(GENERAL_ERROR_MESSAGE, userErrorMessage(failure))
            assertEquals(PDF_READ_ERROR, userErrorMessage(failure, PDF_READ_ERROR))
            assertEquals(
                "Could not recognize this PDF. Use a BNR bond result, share purchase contract or BK Capital statement.",
                safeErrorMessage(
                    "Could not recognize this PDF. Use a BNR bond result, share purchase contract or BK Capital statement.",
                ),
            )
        } finally {
            engine.destroy()
        }
    }
}
