package dev.orestegabo.portfolio.investments

/** Currency supported by Rwandan investment rules; generic portfolio currency keys remain open strings. */
enum class SupportedCurrency(val code: String) {
    RWF("RWF");

    companion object {
        /** Wire values are canonical. Document-specific FRW aliases and case repair belong to their parsers. */
        fun fromCodeOrNull(value: String?): SupportedCurrency? = entries.firstOrNull { it.code == value }
    }
}
