package dev.orestegabo.portfolio.investments

internal enum class NotificationDestination(val label: String) {
    CALENDAR("View calendar"),
    PURCHASE("Upload confirmation"),
    DOCUMENT("Review missing document"),
    ISSUANCE("View issuance results"),
    SECURITY("Review sign-in activity"),
    TARGET("Edit investment goal"),
    REPORT("View report options"),
    RECAP("Watch recap"),
    RECAP_PREVIEW("Watch recap"),
}

internal const val RECAP_NOTIFICATION_ID_PREFIX = "local-year-recap-"
private const val RECAP_NOTIFICATION_KIND = "local-year-recap"
private const val RECAP_PREVIEW_NOTIFICATION_KIND = "local-year-recap-preview"

private fun recapNotificationId(year: Int) = "$RECAP_NOTIFICATION_ID_PREFIX$year"

private fun recapPreviewNotificationId(year: Int) = "${RECAP_NOTIFICATION_ID_PREFIX}preview-$year"

internal fun recapNotificationYear(item: JsonRecord): Int? {
    val year = item.text("recapYear").toIntOrNull() ?: return null
    val date = calendarDate(item.text("date")) ?: return null
    return year.takeIf {
        item.text("kind") == RECAP_NOTIFICATION_KIND &&
            item.text("id") == recapNotificationId(year) &&
            it in 1 until date.year
    }
}

internal fun recapPreviewNotificationYear(item: JsonRecord): Int? {
    val year = item.text("recapYear").toIntOrNull() ?: return null
    val date = calendarDate(item.text("date")) ?: return null
    return year.takeIf {
        item.text("kind") == RECAP_PREVIEW_NOTIFICATION_KIND &&
            item.text("id") == recapPreviewNotificationId(year) &&
            it > 0 &&
            it == date.year
    }
}

internal fun InvestmentRecapNotice.toNotification(): JsonRecord =
    toNotification(recapNotificationId(year), RECAP_NOTIFICATION_KIND)

internal fun InvestmentRecapNotice.toPreviewNotification(): JsonRecord =
    toNotification(recapPreviewNotificationId(year), RECAP_PREVIEW_NOTIFICATION_KIND)

private fun InvestmentRecapNotice.toNotification(id: String, kind: String): JsonRecord =
    JsonRecord()
        .put("id", id)
        .put("kind", kind)
        .put("recapYear", year)
        .put("date", availableOn.toString())
        .put("read", read)

/** Older stored events use action=settings; kind still identifies their specific destination. */
internal fun notificationDestination(item: JsonRecord): NotificationDestination? {
    if (recapNotificationYear(item) != null) return NotificationDestination.RECAP
    if (recapPreviewNotificationYear(item) != null) return NotificationDestination.RECAP_PREVIEW
    fun validId(key: String) = item.text(key).matches(Regex("[A-Za-z0-9_-]{1,120}"))
    return when (NotificationKind.fromWireOrNull(item.text("kind"))) {
        NotificationKind.SECURITY -> if (validId("id")) NotificationDestination.SECURITY else null
        NotificationKind.TARGETS -> NotificationDestination.TARGET
        NotificationKind.REPORTS -> NotificationDestination.REPORT
        NotificationKind.PENDING -> if (validId("purchaseId")) NotificationDestination.PURCHASE else null
        NotificationKind.DOCUMENTS ->
            if (item.text("stage") == "issuance" && validId("documentId")) NotificationDestination.ISSUANCE
            else if (validId("statementId")) NotificationDestination.DOCUMENT else null
        NotificationKind.COUPONS,
        NotificationKind.MATURITIES,
        NotificationKind.SUBSCRIPTIONS ->
            if (calendarDate(item.text("dueDate")) != null) NotificationDestination.CALENDAR else null
        NotificationKind.PRICES,
        null -> null
    }
}
