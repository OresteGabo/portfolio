package dev.orestegabo.portfolio.investments

/** Known inbox/push categories. Unrecognized wire values remain available to generic notification UI. */
enum class NotificationKind(val wireValue: String) {
    PRICES("prices"),
    COUPONS("coupons"),
    MATURITIES("maturities"),
    SUBSCRIPTIONS("subscriptions"),
    PENDING("pending"),
    DOCUMENTS("documents"),
    TARGETS("targets"),
    REPORTS("reports"),
    SECURITY("security");

    companion object {
        fun fromWireOrNull(value: String?): NotificationKind? = entries.firstOrNull { it.wireValue == value }
    }
}

/** Subscription-window stages only; coupon timing and document issuance are different event dimensions. */
enum class SubscriptionStage(val wireValue: String) {
    FORM("form"),
    OPEN("open"),
    CLOSING("closing"),
    CLOSED("closed");

    companion object {
        fun fromWireOrNull(value: String?): SubscriptionStage? = entries.firstOrNull { it.wireValue == value }
    }
}
