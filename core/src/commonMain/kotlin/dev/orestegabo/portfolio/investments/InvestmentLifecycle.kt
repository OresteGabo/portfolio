package dev.orestegabo.portfolio.investments

/** Closed kinds admitted when recording cash activity; coupons use their separate receipt protocol. */
enum class CashLedgerKind(val wireValue: String) {
    DEPOSIT("deposit"),
    WITHDRAWAL("withdrawal"),
    DIVIDEND("dividend"),
    SALE("sale");

    val requiresSharePurchase: Boolean
        get() =
            when (this) {
                DEPOSIT,
                WITHDRAWAL -> false
                DIVIDEND,
                SALE -> true
            }

    companion object {
        /** Exact protocol admission: unknown values remain unknown rather than becoming a deposit or sale. */
        fun fromWireOrNull(wireValue: String?): CashLedgerKind? = entries.firstOrNull { it.wireValue == wireValue }
    }
}

/** Persisted investment lifecycle values. An "all" filter is presentation state, never an investment status. */
enum class InvestmentStatus(val wireValue: String) {
    ACTIVE("active"),
    SUBMITTED("submitted"),
    SOLD("sold"),
    MATURED("matured"),
    /** Recognized by legacy report/calendar reads; write admission must retain its explicit allowed subset. */
    CANCELLED("cancelled");

    companion object {
        fun fromWireOrNull(wireValue: String?): InvestmentStatus? = entries.firstOrNull { it.wireValue == wireValue }
    }
}

/** Requested share orders have a separate lifecycle from executed holdings and submitted bond applications. */
enum class ShareOrderStatus(val wireValue: String) {
    PENDING("pending"),
    EXECUTED("executed"),
    CANCELLED("cancelled");

    companion object {
        fun fromWireOrNull(wireValue: String?): ShareOrderStatus? = entries.firstOrNull { it.wireValue == wireValue }
    }
}
