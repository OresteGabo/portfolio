package dev.orestegabo.portfolio.features.documents

import dev.orestegabo.portfolio.investments.JsonList
import dev.orestegabo.portfolio.investments.JsonRecord
import dev.orestegabo.portfolio.network.PortfolioDataApi
import kotlin.test.*
import kotlinx.coroutines.test.runTest

class StatementResolveActionTest {
    private class Api : PortfolioDataApi {
        val writes = mutableListOf<JsonRecord>()

        override suspend fun request(path: String, method: String, body: JsonRecord?): JsonRecord {
            if (method == "POST") {
                check(path == "/api/bonds/statement-items/item/resolve")
                writes += JsonRecord(requireNotNull(body).toString())
                return JsonRecord().put("rows", JsonList(listOf(JsonRecord().put("id", "item"))))
            }
            check(path == "/api/bonds/statement-items")
            return JsonRecord().put("items", JsonList())
        }

        override suspend fun bytes(path: String, method: String, body: JsonRecord?): ByteArray = error("No PDF read")
    }

    @Test
    fun nullableTargetSelectsClearWhileEveryNonNullTargetKeepsTheLinkPayload() = runTest {
        for (target in listOf(null, "", "purchase")) {
            val api = Api()
            val statements = PortfolioStatements({ api }) { error("Resolving evidence does not refresh purchases") }
            val row =
                JsonRecord()
                    .put("id", "item")
                    .put("decisions", JsonList(listOf(JsonRecord().put("at", "2026-12-01T10:00:00Z"))))
            var completed = false
            statements.resolve(row, target, "  Checked the original contract  ") { completed = true }
            val payload = api.writes.single()
            assertEquals(if (target == null) "clear" else "link", payload.text("action"))
            assertEquals(target.orEmpty(), payload.text("purchaseId"))
            assertEquals("Checked the original contract", payload.text("reason"))
            assertEquals("2026-12-01T10:00:00Z", payload.text("expectedDecisionAt"))
            assertTrue(completed)
        }
    }

    @Test
    fun invalidRecordOrReasonCannotSubmitADecision() = runTest {
        for ((id, reason) in listOf("bad/id" to "Checked", "item" to " a ", "item" to "x".repeat(501))) {
            val api = Api()
            val statements = PortfolioStatements({ api }) {}
            val failure =
                assertFailsWith<IllegalArgumentException> {
                    statements.resolve(JsonRecord().put("id", id), "purchase", reason) { fail("Must not complete") }
                }
            assertEquals("Explain the reconciliation correction.", failure.message)
            assertTrue(api.writes.isEmpty())
        }
    }
}
