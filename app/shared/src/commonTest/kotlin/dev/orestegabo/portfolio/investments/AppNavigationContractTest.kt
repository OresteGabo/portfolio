package dev.orestegabo.portfolio.investments

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.*

class AppNavigationContractTest {
    private val scope =
        object : SaverScope {
            override fun canBeSaved(value: Any) = true
        }

    @Test
    fun presentationPreferencesKeepStoredKeysAndRejectUnknownValues() {
        assertEquals(listOf("system", "light", "dark"), UiThemeMode.entries.map { it.wireValue })
        assertEquals(listOf("area", "line", "bars"), PortfolioChartStyle.entries.map { it.wireValue })
        UiThemeMode.entries.forEach {
            assertEquals(it.wireValue, with(uiThemeModeSaver) { scope.save(it) })
            assertEquals(it, uiThemeModeSaver.restore(it.wireValue))
        }
        PortfolioChartStyle.entries.forEach {
            assertEquals(it.wireValue, with(portfolioChartStyleSaver) { scope.save(it) })
            assertEquals(it, portfolioChartStyleSaver.restore(it.wireValue))
        }
        assertNull(UiThemeMode.fromWireOrNull("DARK"))
        assertNull(UiThemeMode.fromWireOrNull(" light "))
        assertNull(PortfolioChartStyle.fromWireOrNull("future"))
    }

    @Test
    fun destinationsKeepLegacySavedRouteKeysAndLabels() {
        val keys = listOf("Portfolio", "Calendar", "Documents", "Stocks", "Settings", "Notifications")
        assertEquals(keys, AppDestination.entries.map { it.routeKey })
        AppDestination.entries.forEach { destination ->
            assertEquals(destination, appDestinationSaver.restore(destination.routeKey))
            assertEquals(destination.routeKey, with(appDestinationSaver) { scope.save(destination) })
        }
        assertEquals("Home", AppDestination.PORTFOLIO.label)
        assertEquals("Markets", AppDestination.STOCKS.label)
        assertNull(AppDestination.fromRouteKeyOrNull("portfolio"))
        assertNull(appDestinationSaver.restore("Future route"))
    }

    @Test
    fun documentAndPanelKeysKeepTheirExistingCaseAndAbsentState() {
        DocumentSection.entries.forEach {
            assertEquals(it.wireValue, with(documentSectionSaver) { scope.save(it) })
            assertEquals(it, documentSectionSaver.restore(it.wireValue))
        }
        NotificationPanel.entries.forEach {
            assertEquals(it.wireValue, with(notificationPanelSaver) { scope.save(it) })
            assertEquals(it, notificationPanelSaver.restore(it.wireValue))
        }
        assertNull(DocumentSection.fromWireOrNull("library"))
        assertNull(NotificationPanel.fromWireOrNull("unknown"))
        assertNull(notificationPanelSaver.restore(""))
    }
}
