package dev.orestegabo.portfolio.investments

import androidx.compose.runtime.saveable.Saver

/** Stable saved route keys are independent of enum names and translated presentation labels. */
internal enum class AppDestination(val routeKey: String, val label: String) {
    PORTFOLIO("Portfolio", "Home"),
    CALENDAR("Calendar", "Calendar"),
    DOCUMENTS("Documents", "Documents"),
    STOCKS("Stocks", "Markets"),
    SETTINGS("Settings", "Settings"),
    NOTIFICATIONS("Notifications", "Notifications");

    companion object {
        fun fromRouteKeyOrNull(value: String?): AppDestination? = entries.find { it.routeKey == value }
    }
}

internal val appDestinationSaver =
    Saver<AppDestination, String>(
        save = { it.routeKey },
        restore = AppDestination::fromRouteKeyOrNull,
    )

internal enum class DocumentSection(val wireValue: String) {
    LIBRARY("Library"),
    IMPORT("Import");

    companion object {
        fun fromWireOrNull(value: String?): DocumentSection? = entries.find { it.wireValue == value }
    }
}

internal val documentSectionSaver =
    Saver<DocumentSection, String>(
        save = { it.wireValue },
        restore = DocumentSection::fromWireOrNull,
    )

internal enum class NotificationPanel(val wireValue: String) {
    SECURITY("security"),
    TARGET("target"),
    REPORT("report"),
    PREFERENCES("preferences");

    companion object {
        fun fromWireOrNull(value: String?): NotificationPanel? = entries.find { it.wireValue == value }
    }
}

// The empty saved value represents the absent panel; legacy non-null string keys still restore verbatim.
internal val notificationPanelSaver =
    Saver<NotificationPanel?, String>(
        save = { it?.wireValue.orEmpty() },
        restore = NotificationPanel::fromWireOrNull,
    )
