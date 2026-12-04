package dev.orestegabo.portfolio.investments

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InvestmentScreenSelectorsTest {
    private val scope =
        object : SaverScope {
            override fun canBeSaved(value: Any) = value is String
        }

    @Test
    fun paymentPeriodRestoresLegacyKeysAndKeepsChipOrder() {
        assertEquals(listOf("Upcoming", "Past"), BondPaymentPeriod.entries.map { it.savedKey })
        for (period in BondPaymentPeriod.entries) {
            assertEquals(period.savedKey, with(bondPaymentPeriodSaver) { scope.save(period) })
            assertEquals(period, bondPaymentPeriodSaver.restore(period.savedKey))
        }
        for (unknown in listOf("", "UPCOMING", "upcoming", " Past", "Future")) {
            assertNull(bondPaymentPeriodSaver.restore(unknown), unknown)
        }
        assertNull(BondPaymentPeriod.fromSavedKeyOrNull(null))
    }

    @Test
    fun investmentToolSectionsRestoreExistingKeysWithoutChangingChoiceLabels() {
        assertEquals(listOf("Cash flows", "Buying fees"), InvestmentToolSection.entries.map { it.savedKey })
        for (section in InvestmentToolSection.entries) {
            assertEquals(section.savedKey, with(investmentToolSectionSaver) { scope.save(section) })
            assertEquals(section, investmentToolSectionSaver.restore(section.savedKey))
        }
        for (unknown in listOf("", "CASH_FLOWS", "cash flows", "Buying fees ", "Future")) {
            assertNull(investmentToolSectionSaver.restore(unknown), unknown)
        }
        assertNull(InvestmentToolSection.fromSavedKeyOrNull(null))
    }
}
