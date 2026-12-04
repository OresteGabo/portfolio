package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificationContractsTest {
    @Test
    fun notificationKindsRetainTheirExactInboxAndPushWireValues() {
        val expected =
            listOf(
                "prices",
                "coupons",
                "maturities",
                "subscriptions",
                "pending",
                "documents",
                "targets",
                "reports",
                "security",
            )
        assertEquals(expected, NotificationKind.entries.map { it.wireValue })
        for (kind in NotificationKind.entries) {
            val stored = JsonRecord(JsonRecord().put("kind", kind.wireValue).toString())
            assertEquals(kind, NotificationKind.fromWireOrNull(stored.text("kind")))
        }
        for (unknown in
            listOf(null, "", "unknown", "SUBSCRIPTIONS", "Subscriptions", " subscriptions", "subscriptions ")) {
            assertNull(NotificationKind.fromWireOrNull(unknown), unknown)
        }
    }

    @Test
    fun subscriptionStagesDoNotCoerceUnknownValuesOrUnrelatedNotificationStages() {
        assertEquals(listOf("form", "open", "closing", "closed"), SubscriptionStage.entries.map { it.wireValue })
        for (stage in SubscriptionStage.entries) {
            val stored = JsonRecord(JsonRecord().put("stage", stage.wireValue).toString())
            assertEquals(stage, SubscriptionStage.fromWireOrNull(stored.text("stage")))
        }
        for (unknown in listOf(null, "", "OPEN", "Open", " open", "open ", "soon", "issuance", "future-stage")) {
            assertNull(SubscriptionStage.fromWireOrNull(unknown), unknown)
        }
    }
}
