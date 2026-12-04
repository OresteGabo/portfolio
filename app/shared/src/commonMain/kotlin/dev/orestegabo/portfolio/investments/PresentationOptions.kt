package dev.orestegabo.portfolio.investments

import androidx.compose.runtime.saveable.Saver

internal enum class UiThemeMode(val wireValue: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromWireOrNull(value: String?): UiThemeMode? = entries.find { it.wireValue == value }
    }
}

internal val uiThemeModeSaver =
    Saver<UiThemeMode, String>(
        save = { it.wireValue },
        restore = UiThemeMode::fromWireOrNull,
    )

internal enum class PortfolioChartStyle(val wireValue: String) {
    AREA("area"),
    LINE("line"),
    BARS("bars");

    companion object {
        fun fromWireOrNull(value: String?): PortfolioChartStyle? = entries.find { it.wireValue == value }
    }
}

internal val portfolioChartStyleSaver =
    Saver<PortfolioChartStyle, String>(
        save = { it.wireValue },
        restore = PortfolioChartStyle::fromWireOrNull,
    )
