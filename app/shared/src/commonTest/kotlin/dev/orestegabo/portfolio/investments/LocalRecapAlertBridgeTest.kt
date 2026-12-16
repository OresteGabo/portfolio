package dev.orestegabo.portfolio.investments

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LocalRecapAlertBridgeTest {
    @Test
    fun notificationTapResolvesOnlyOnceForItsAccount() {
        val account = InvestmentRecapWorkspace("https://example.test|account")
        val tag = investmentRecapStoreName(account.key)
        val tap = LocalRecapAlertTap(tag, 2026)
        try {
            LocalRecapAlertBridge.open(tag, "2026")
            assertEquals(tap, LocalRecapAlertBridge.pendingTap)
            assertEquals(tap, LocalRecapAlertBridge.takeTap(account))
            assertNull(LocalRecapAlertBridge.takeTap(account))

            LocalRecapAlertBridge.open(tag, "2026")
            assertNull(LocalRecapAlertBridge.takeTap(InvestmentRecapWorkspace("https://example.test|other")))
            assertNull(LocalRecapAlertBridge.takeTap(account))
        } finally {
            LocalRecapAlertBridge.clear()
        }
    }

    @Test
    fun malformedNotificationsNeverQueueARecap() {
        val account = InvestmentRecapWorkspace("https://example.test|account")
        try {
            LocalRecapAlertBridge.open(account.key, "2026")
            LocalRecapAlertBridge.open(investmentRecapStoreName(account.key), "02026")
            assertNull(LocalRecapAlertBridge.pendingTap)
        } finally {
            LocalRecapAlertBridge.clear()
        }
    }
}
