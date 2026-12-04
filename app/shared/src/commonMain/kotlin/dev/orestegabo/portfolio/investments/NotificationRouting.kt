package dev.orestegabo.portfolio.investments

internal enum class NotificationDestination(val label: String) {
    CALENDAR("View calendar"),
    PURCHASE("Upload confirmation"),
    DOCUMENT("Review missing document"),
    ISSUANCE("View issuance results"),
    SECURITY("Review sign-in activity"),
    TARGET("Edit investment goal"),
    REPORT("View report options"),
}

/** Older stored events use action=settings; kind still identifies their specific destination. */
internal fun notificationDestination(item: JsonRecord): NotificationDestination? {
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
