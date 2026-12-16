package dev.orestegabo.portfolio.investments

import kotlin.test.*
import kotlinx.datetime.LocalDate

class NotificationRoutingTest {
    private fun event(kind: String) =
        JsonRecord().put("id", "notification-1").put("kind", kind).put("action", "settings")

    @Test
    fun legacySettingsActionsResolveByTheirActualCategory() {
        assertEquals(NotificationDestination.SECURITY, notificationDestination(event("security")))
        assertEquals(NotificationDestination.TARGET, notificationDestination(event("targets")))
        assertEquals(NotificationDestination.REPORT, notificationDestination(event("reports")))
        assertEquals("Review sign-in activity", notificationDestination(event("security"))!!.label)
    }

    @Test
    fun financialLinksKeepTheirExactDateAndRecordContext() {
        assertEquals(
            NotificationDestination.CALENDAR,
            notificationDestination(event("coupons").put("dueDate", "2027-01-15")),
        )
        assertEquals(
            NotificationDestination.CALENDAR,
            notificationDestination(event("maturities").put("dueDate", "2033-07-08")),
        )
        assertEquals(
            NotificationDestination.PURCHASE,
            notificationDestination(event("pending").put("purchaseId", "purchase-1")),
        )
        assertEquals(
            NotificationDestination.DOCUMENT,
            notificationDestination(event("documents").put("statementId", "statement-1")),
        )
    }

    @Test
    fun sharedIssuanceNotificationOpensOnlyItsExactSafePdf() {
        assertEquals(
            NotificationDestination.ISSUANCE,
            notificationDestination(event("documents").put("stage", "issuance").put("documentId", "report-123")),
        )
        assertNull(
            notificationDestination(event("documents").put("stage", "issuance").put("documentId", "../private/other")),
        )
    }

    @Test
    fun unsupportedOrInvalidTargetsDoNotFallBackToUnrelatedSettings() {
        assertNull(notificationDestination(event("unknown")))
        assertNull(notificationDestination(event("prices")))
        assertNull(notificationDestination(event("pending")))
        assertNull(notificationDestination(event("documents").put("statementId", "../auth/session")))
        assertNull(notificationDestination(event("coupons").put("dueDate", "2027-02-30")))
        assertNull(notificationDestination(event("security").put("id", "")))
    }

    @Test
    fun recapNotificationOnlyOpensItsExactCompletedYear() {
        val notification = InvestmentRecapNotice(2025, LocalDate(2026, 1, 1)).toNotification()
        assertEquals(NotificationDestination.RECAP, notificationDestination(notification))
        assertEquals(2025, recapNotificationYear(notification))
        assertFalse(notification.has("amount"))
        assertFalse(notification.has("url"))
        assertNull(notificationDestination(JsonRecord(notification.toString()).put("recapYear", 2024)))
        assertNull(notificationDestination(JsonRecord(notification.toString()).put("id", "unrelated")))
        assertNull(notificationDestination(JsonRecord(notification.toString()).put("date", "2025-12-31")))
    }

    @Test
    fun recapPreviewNotificationOpensTheYearMatchingItsDate() {
        val notification = InvestmentRecapNotice(2026, LocalDate(2026, 12, 17)).toPreviewNotification()
        assertEquals(NotificationDestination.RECAP_PREVIEW, notificationDestination(notification))
        assertEquals(2026, recapPreviewNotificationYear(notification))
        assertNull(recapNotificationYear(notification))
        assertFalse(notification.has("amount"))
        assertFalse(notification.has("url"))
        assertNull(notificationDestination(JsonRecord(notification.toString()).put("recapYear", 2025)))
        assertNull(notificationDestination(JsonRecord(notification.toString()).put("id", "local-year-recap-2026")))
        assertNull(notificationDestination(JsonRecord(notification.toString()).put("date", "2027-01-01")))
    }

    @Test
    fun subscriptionStageDecodingDoesNotChangeDateRoutingOrNormalizeWireValues() {
        for (stage in listOf("form", "open", "closing", "closed", "future-stage", "OPEN", "")) {
            assertEquals(
                NotificationDestination.CALENDAR,
                notificationDestination(event("subscriptions").put("stage", stage).put("dueDate", "2027-03-19")),
                stage,
            )
        }
        for (kind in listOf("Subscriptions", "SUBSCRIPTIONS", " subscriptions", "subscriptions ")) {
            assertNull(notificationDestination(event(kind).put("dueDate", "2027-03-19")), kind)
        }
        assertNull(notificationDestination(event("documents").put("stage", "ISSUANCE").put("documentId", "report-123")))
    }
}
