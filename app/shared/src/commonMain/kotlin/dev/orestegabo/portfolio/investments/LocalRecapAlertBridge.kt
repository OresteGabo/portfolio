package dev.orestegabo.portfolio.investments

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal data class LocalRecapAlertTap(val workspaceTag: String, val year: Int)

/** Device-local delivery only. The app resolves the preview after authentication. */
object LocalRecapAlertBridge {
    private val workspacePattern = Regex("recap-[a-f0-9]{64}")
    private var showAlert: ((String, String, String, String) -> Unit)? = null
    private var clearAlert: (() -> Unit)? = null

    internal var pendingTap by mutableStateOf<LocalRecapAlertTap?>(null)
        private set

    fun install(show: (String, String, String, String) -> Unit, clear: () -> Unit) {
        showAlert = show
        clearAlert = clear
    }

    internal fun post(workspace: InvestmentRecapWorkspace, year: Int) {
        showAlert?.invoke(
            investmentRecapStoreName(workspace.key),
            year.toString(),
            localized("Your recap is ready"),
            localized("Tap to watch your recap in Inzira."),
        )
    }

    fun open(workspaceTag: String, year: String) {
        if (!workspacePattern.matches(workspaceTag)) return
        val parsed = year.toIntOrNull()?.takeIf { it in 1900..9999 && it.toString() == year } ?: return
        pendingTap = LocalRecapAlertTap(workspaceTag, parsed)
    }

    internal fun takeTap(workspace: InvestmentRecapWorkspace): LocalRecapAlertTap? {
        val request = pendingTap
        pendingTap = null
        return request?.takeIf { it.workspaceTag == investmentRecapStoreName(workspace.key) }
    }

    internal fun clear() {
        pendingTap = null
        clearAlert?.invoke()
    }
}
