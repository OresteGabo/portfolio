package dev.orestegabo.portfolio.investments

/** Supported PDF review variants. Wire values remain independent of Kotlin enum names. */
enum class InvestmentDocumentKind(val wireValue: String) {
    BOND("bond"),
    EQUITY("equity"),
    BOND_APPLICATION("bond-application"),
    BOND_ISSUANCE("bond-issuance"),
    STATEMENT("statement");

    companion object {
        /** Exact admission: unknown, missing or differently formatted values never become another kind. */
        fun fromWireOrNull(value: String?): InvestmentDocumentKind? = entries.firstOrNull { it.wireValue == value }
    }
}
