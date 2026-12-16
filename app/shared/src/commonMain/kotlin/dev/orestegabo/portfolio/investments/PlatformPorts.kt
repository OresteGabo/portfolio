package dev.orestegabo.portfolio.investments

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

@Composable expect fun PlatformSystemBarAppearance(darkTheme: Boolean)

interface ServerSettings {
    fun readSessionChoice(): String? = null

    fun writeSessionChoice(value: String?) {}

    fun readImportHintDismissed(): Boolean = false

    fun writeImportHintDismissed(dismissed: Boolean) {}

    fun readBrandIntroCompleted(): Boolean = false

    fun writeBrandIntroCompleted(completed: Boolean) {}

    fun readOnboardingCompleted(): Boolean = false

    fun writeOnboardingCompleted(completed: Boolean) {}

    fun readLanguage(): String? = null

    fun writeLanguage(language: String) {}

    fun readScreenCaptureAllowed(): Boolean = false

    fun writeScreenCaptureAllowed(allowed: Boolean) {}

    fun readShakeToHideEnabled(): Boolean = true

    fun writeShakeToHideEnabled(enabled: Boolean) {}

    fun readNumbersHidden(): Boolean = false

    fun writeNumbersHidden(hidden: Boolean) {}

    fun forgetInvestmentGoal(account: String) {
        forgetMonthlyTarget(account)
    }

    fun readInvestmentGoal(account: String): String? = null

    fun writeInvestmentGoal(account: String, goal: String) {}

    fun investmentRecapStorage(workspace: String): GuestSnapshotStorage? = null

    suspend fun deleteInvestmentRecapStorage(workspace: String) {}

    fun forgetMonthlyTarget(account: String) {}

    fun readMonthlyTarget(account: String): Long? = null

    fun writeMonthlyTarget(account: String, amount: Long) {}

    fun readImportHistory(account: String): String? = null

    fun writeImportHistory(account: String, history: String) {}

    /** Account/origin-scoped public closing prices; contains no private investment records. */
    fun readCachedEquityQuotes(account: String): String? = null

    fun writeCachedEquityQuotes(account: String, quotes: String?) {}

    fun readOrigin(): String?

    fun writeOrigin(origin: String)

    fun readChartStyle(): String? = null

    fun writeChartStyle(style: String) {}

    fun readTheme(): String? = null

    fun writeTheme(theme: String) {}
}

interface NativeActions : PdfPicker {
    val interactingWithSystem: Boolean
        get() = false

    suspend fun offerPasswordSave(origin: String, email: String, password: String) {}

    /** Optional host capability: the default throws if no backup picker is supplied. */
    suspend fun pickBackup(): ByteArray? = error("Backup file selection is unavailable.")

    /** Optional host capability: the default throws if no backup exporter is supplied. */
    suspend fun saveBackup(fileName: String, bytes: ByteArray): Boolean = error("Backup export is unavailable.")

    suspend fun savePdf(fileName: String, bytes: ByteArray): Boolean

    /** Present native sharing, including available save/export actions. */
    suspend fun sharePdf(fileName: String, bytes: ByteArray): Boolean = savePdf(fileName, bytes)

    fun openUrl(url: String)

    /** Open a draft in the mail app; platforms without one can share the address. */
    fun openEmail(address: String) {
        shareText(address)
    }

    /** Opens an editable draft; true means a mail handler opened, never that a report was sent. */
    suspend fun composeEmail(address: String, subject: String, body: String): Boolean = false

    fun shareText(text: String)
}

interface InvestmentEngine {
    var onProgress: (String) -> Unit

    suspend fun run(command: String, payload: JsonRecord = JsonRecord(), pdf: ByteArray? = null): JsonRecord

    fun cancel()

    fun destroy()
}

@Composable expect fun rememberServerSettings(): ServerSettings

@Composable expect fun rememberNativeActions(): NativeActions

@Composable expect fun rememberInvestmentEngine(): InvestmentEngine

@Composable expect fun PlatformBackHandler(enabled: Boolean, back: () -> Unit)

val LocalImportEngine = staticCompositionLocalOf<InvestmentEngine?> { null }

val LocalNativeActions = staticCompositionLocalOf<NativeActions> { error("Missing native actions") }
