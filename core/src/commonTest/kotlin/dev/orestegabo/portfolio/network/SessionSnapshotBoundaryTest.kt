package dev.orestegabo.portfolio.network

import dev.orestegabo.portfolio.investments.JsonList
import dev.orestegabo.portfolio.investments.JsonRecord
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** Synthetic snapshots protect the public session boundary while its storage implementation moves. */
class SessionSnapshotBoundaryTest {
    private val origin = "https://sessions.example.test"

    private fun cookie(
        name: String = "bonds_session_v2",
        value: String = "synthetic-original",
        path: String = "/",
    ): JsonRecord =
        JsonRecord()
            .put("name", name)
            .put("value", value)
            .put("domain", "sessions.example.test")
            .put("path", path)
            .put("encoding", "RAW")
            .put("secure", true)
            .put("httpOnly", true)
            .put("expiresAt", null)

    private fun snapshot(vararg cookies: JsonRecord): String =
        JsonRecord().put("origin", origin).put("cookies", JsonList(cookies.toList())).toString()

    @Test
    fun snapshotsKeepOnlySessionNamesAndPreserveCookieAttributes() = runTest {
        val api = PortfolioApi(origin, MockEngine { respond("{}") })
        try {
            api.restoreSession(
                snapshot(
                    cookie("unrelated", "synthetic-unrelated"),
                    cookie("bonds_session_v2", "synthetic-v2", "/api"),
                    cookie("__Host-bonds_session", "synthetic-host"),
                ),
            )
            val saved = JsonRecord(api.sessionSnapshot())
            assertEquals(origin, saved.text("origin"))
            val rows = saved.rows("cookies")
            assertEquals(listOf("bonds_session_v2", "__Host-bonds_session"), rows.map { it.text("name") })
            assertEquals(listOf("synthetic-v2", "synthetic-host"), rows.map { it.text("value") })
            assertEquals(listOf("/api", "/"), rows.map { it.text("path") })
            for (row in rows) {
                assertEquals("sessions.example.test", row.text("domain"))
                assertEquals("RAW", row.text("encoding"))
                assertTrue(row.optBoolean("secure"))
                assertTrue(row.optBoolean("httpOnly"))
                assertTrue(row.isNull("expiresAt"))
            }
            assertTrue(api.hasSession())
        } finally {
            api.close()
        }
    }

    @Test
    fun replacingTheSameCookieKeepsItsPositionWhileDifferentPathsStaySeparate() = runTest {
        val sent = mutableListOf<String>()
        val api =
            PortfolioApi(
                origin,
                MockEngine { request ->
                    sent += request.headers[HttpHeaders.Cookie].orEmpty()
                    respond("{}")
                },
            )
        try {
            api.restoreSession(
                snapshot(
                    cookie(value = "synthetic-first"),
                    cookie(value = "synthetic-path", path = "/api"),
                    cookie(value = "synthetic-replacement"),
                ),
            )
            val rows = JsonRecord(api.sessionSnapshot()).rows("cookies")
            assertEquals(listOf("/", "/api"), rows.map { it.text("path") })
            assertEquals(listOf("synthetic-replacement", "synthetic-path"), rows.map { it.text("value") })
            api.request("/api/bonds/purchases")
            assertTrue(sent.single().contains("synthetic-replacement"))
            assertTrue(sent.single().contains("synthetic-path"))
            assertFalse(sent.single().contains("synthetic-first"))
        } finally {
            api.close()
        }
    }

    @Test
    fun invalidRestorationLeavesTheCurrentSessionIntactBeforeReplacement() = runTest {
        val api = PortfolioApi(origin, MockEngine { respond("{}") })
        try {
            api.restoreSession(snapshot(cookie()))
            val original = api.sessionSnapshot()
            val invalidRows =
                listOf(
                    cookie().put("domain", "other.example.test"),
                    cookie().put("path", "relative"),
                    cookie().put("path", "/api/../private"),
                    cookie().put("name", "invalid name"),
                    cookie().put("value", "bad;value"),
                    cookie().put("value", "bad\r\nvalue"),
                    cookie().put("value", "x".repeat(8193)),
                    cookie().put("encoding", "UNKNOWN"),
                )
            for (invalid in invalidRows) {
                assertFailsWith<IllegalArgumentException> {
                    api.restoreSession(snapshot(cookie(value = "synthetic-new"), invalid))
                }
                assertEquals(original, api.sessionSnapshot())
            }
            assertFailsWith<IllegalArgumentException> {
                api.restoreSession(snapshot(*Array(17) { cookie() }))
            }
            assertEquals(original, api.sessionSnapshot())
            assertFailsWith<IllegalArgumentException> {
                api.restoreSession(" ".repeat(32_769))
            }
            assertEquals(original, api.sessionSnapshot())
        } finally {
            api.close()
        }
    }

    @Test
    fun expiredRowsAreSkippedBeforeFieldValidationAndClearRemovesAllCookies() = runTest {
        val api = PortfolioApi(origin, MockEngine { respond("{}") })
        try {
            // Legacy ordering: an expired row is discarded before its other fields are examined.
            api.restoreSession(
                snapshot(
                    cookie().put("expiresAt", 1).put("domain", "invalid.example.test").put("encoding", "UNKNOWN"),
                    cookie(value = "synthetic-current"),
                ),
            )
            assertEquals("synthetic-current", JsonRecord(api.sessionSnapshot()).rows("cookies").single().text("value"))
            api.clearSession()
            assertFalse(api.hasSession())
            assertEquals(emptyList(), JsonRecord(api.sessionSnapshot()).rows("cookies"))
        } finally {
            api.close()
        }
    }
}
