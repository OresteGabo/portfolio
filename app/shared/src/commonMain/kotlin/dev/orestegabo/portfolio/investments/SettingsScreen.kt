package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate

@Composable
fun SettingsScreen(
    model: PortfolioModel,
    theme: String,
    changeTheme: (String) -> Unit,
    chartStyle: String,
    changeChartStyle: (String) -> Unit,
    openSimulator: () -> Unit,
    openEducation: () -> Unit,
    openBond: (JsonRecord) -> Unit,
    openLegal: () -> Unit = {},
    openAbout: () -> Unit = {},
    openIntroduction: () -> Unit = {},
    openInvestmentTools: () -> Unit = {},
    openSignInActivity: () -> Unit = {},
    openGuest: () -> Unit = {},
    openIssueReport: () -> Unit = {},
    page: String? = null,
    openPage: (String?) -> Unit = {},
    search: String = "",
    recapToday: LocalDate = Today,
    presentedRecapYear: Int? = null,
    openRecap: ((Int) -> Unit)? = null,
    openLaunchRecap: ((InvestmentYearRecap?) -> Unit)? = null,
) {
    val actions = LocalNativeActions.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val destinations =
        settingsDestinations(
            model.isGuest,
            model.user?.optBoolean("isOwner") == true,
            model.isGuest && !model.sampleGuest,
            HomeWidgetBridge.available,
            NativePushBridge.available,
            model.canDeleteAccount,
            model.secureSignInEnabled,
        )
    val currentPage = destinations.firstOrNull { it.key == page }?.key
    fun navigate(destination: SettingsDestination) {
        keyboard?.hide()
        focus.clearFocus()
        openPage(destination.key)
    }

    var setupSecure by remember { mutableStateOf(false) }
    var targetExpanded by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var deletionPassword by remember { mutableStateOf("") }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    val recapWorkspace = model.investmentRecapWorkspace.takeIf { currentPage == "investing" && openRecap != null }
    val recaps = model.investmentRecaps.takeIf { recapWorkspace != null }
    val historyComplete = model.investmentRecapHistoryAvailable
    val savedPortfolio = model.viewingSavedPortfolio
    val portfolioSyncing = model.portfolioSyncing
    val busy = model.busy
    val launchRequested = openLaunchRecap != null
    val year = recapToday.year
    var requestedHistory by remember(recapWorkspace, year) { mutableStateOf(false) }
    var archiveFailed by remember(recapWorkspace, year) { mutableStateOf(false) }
    var preparingRecaps by remember(recapWorkspace, year) { mutableStateOf(false) }
    var recapRetry by remember(recapWorkspace, year) { mutableIntStateOf(0) }
    val needsHistory =
        recapWorkspace != null &&
            !historyComplete &&
            !savedPortfolio &&
            (launchRequested || recaps?.recaps?.any { it.year == year - 1 } != true)

    LaunchedEffect(needsHistory, busy, portfolioSyncing, recaps, archiveFailed, recapRetry) {
        if (needsHistory && !requestedHistory && !busy && !portfolioSyncing && recaps != null && !archiveFailed) {
            requestedHistory = true
            model.loadInvestmentRecapHistory()
        }
    }
    LaunchedEffect(recapWorkspace, year, historyComplete, savedPortfolio, portfolioSyncing, busy, recapRetry) {
        if (recapWorkspace != null) {
            preparingRecaps = true
            try {
                archiveFailed = !model.prepareInvestmentRecaps(recapToday)
            } finally {
                preparingRecaps = false
            }
        }
    }
    val numbersHidden = LocalNumbersHidden.current
    LaunchedEffect(recaps, presentedRecapYear, year, dialog, numbersHidden, launchRequested) {
        val latest = recaps?.recaps?.firstOrNull { it.year == year - 1 }
        if (
            latest != null &&
                (presentedRecapYear ?: Int.MIN_VALUE) < latest.year &&
                (recaps.lastPresentedYear ?: Int.MIN_VALUE) < latest.year &&
                dialog == null &&
                !numbersHidden &&
                !launchRequested
        )
            openRecap?.invoke(latest.year)
    }
    LaunchedEffect(
        recapToday,
        recapWorkspace,
        launchRequested,
        recaps,
        historyComplete,
        savedPortfolio,
        portfolioSyncing,
        busy,
        requestedHistory,
        preparingRecaps,
        archiveFailed,
        dialog,
    ) {
        val open = openLaunchRecap ?: return@LaunchedEffect
        if (recapWorkspace == null || busy || portfolioSyncing || preparingRecaps || dialog != null)
            return@LaunchedEffect
        if (recaps == null && !archiveFailed) return@LaunchedEffect
        if (!historyComplete && !savedPortfolio && !archiveFailed && !requestedHistory) return@LaunchedEffect
        val preview = model.previewInvestmentRecap(recapToday)
        if (recapWorkspace != model.investmentRecapWorkspace || model.locked) return@LaunchedEffect
        val recordedActivity = preview?.takeIf { it.invested > 0.0 || it.purchases?.hasActivity == true }
        open(recordedActivity ?: recaps?.recaps?.firstOrNull() ?: preview)
    }
    var ownerSection by rememberSaveable { mutableStateOf<String?>(null) }
    val administration = remember(model) { PortfolioAdministration({ model.api }, model::action) }
    var publisherChange by remember { mutableStateOf<JsonRecord?>(null) }
    val email = model.user?.text("email").orEmpty()
    val owner = model.user?.optBoolean("isOwner") == true
    fun loadOwner(section: String) {
        ownerSection = section
        administration.load(section)
    }

    publisherChange
        ?.takeIf { owner }
        ?.let { account ->
            val enabled = !account.optBoolean("canPublishPublicData")
            SettingsPublisherDialog(
                account.text("email"),
                enabled,
                model.busy,
                onConfirm = { administration.setPublisher(account, enabled) { publisherChange = null } },
                onDismiss = { publisherChange = null },
            )
        }

    if (dialog == "guestPrivacy")
        SettingsInformationDialog(
            "Private on-device imports",
            "PDFs are parsed and saved locally. They are not sent to Inzira or an AI service. Selecting a file from a cloud provider may download it through that provider. Sharing a PDF sends it only to the destination you choose.",
            onDismiss = { dialog = null },
        )

    // In-scene financial editors must overlay the list, not become another child of the app's Column.
    Box(Modifier.fillMaxSize()) {
        key(currentPage) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                if (currentPage == null && search.isBlank() && model.isGuest)
                    item { GuestStorageSettings(model, openGuest) }
                else if (currentPage == null && search.isBlank())
                    item {
                        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(
                                Modifier.fillMaxWidth().padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                    AppIcon(
                                        Icons.Outlined.Person,
                                        null,
                                        Modifier.padding(14.dp).size(28.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AppText(
                                        email,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    AppText(
                                        if (owner) "Owner account" else "Personal account",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                if (currentPage == null) {
                    if (search.isBlank())
                        item {
                            SettingsSection("Preferences") {
                                destinations.forEachIndexed { index, destination ->
                                    if (index > 0) SettingsDivider()
                                    SettingsRow(
                                        settingsDestinationIcon(destination.key),
                                        destination.title,
                                        destination.summary,
                                        onClick = { navigate(destination) },
                                    )
                                }
                            }
                        }
                    else {
                        val results = searchSettings(destinations, search) { localized(it) }
                        if (results.isEmpty())
                            item {
                                EmptyState(
                                    "No settings found",
                                    Icons.Outlined.Search,
                                    compact = true,
                                    description = "Try a different word, such as privacy or goal.",
                                )
                            }
                        results.forEach { result ->
                            item(key = "${result.destination.key}:${result.label}") {
                                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                                    SettingsRow(
                                        settingsDestinationIcon(result.destination.key),
                                        result.label,
                                        result.destination.title,
                                        onClick = { navigate(result.destination) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (currentPage == "notifications" && !model.isGuest)
                    item {
                        SettingsNotificationSection(onPreferences = { dialog = "notifications" })
                    }
                if (currentPage == "notifications" && HomeWidgetBridge.available && !model.isGuest)
                    item {
                        SettingsWidgetSection(
                            onSmallWidget = { HomeWidgetBridge.requestPin(false) },
                            onMediumWidget = { HomeWidgetBridge.requestPin(true) },
                        )
                    }
                if (currentPage == "privacy")
                    item {
                        SettingsPrivacySection(
                            model,
                            onPrivacy = { if (model.isGuest) dialog = "guestPrivacy" else dialog = "privacy" },
                            onDeleteAccount = {
                                deletionPassword = ""
                                dialog = "deleteAccount"
                            },
                        )
                    }
                if (currentPage == "appearance")
                    item {
                        SettingsAppearanceSection(
                            theme,
                            changeTheme,
                            chartStyle,
                            onChartStyle = { dialog = "chartStyle" },
                        )
                    }
                if (currentPage == "investing")
                    item {
                        SettingsInvestingSection(
                            model,
                            targetExpanded,
                            onToggleGoal = { targetExpanded = !targetExpanded },
                            onEditGoal = { dialog = "investmentTarget" },
                        )
                    }
                if (currentPage == "investing") {
                    val reviews = recaps?.recaps.orEmpty().filter { it.year < year }
                    val historyLoading =
                        needsHistory && !archiveFailed && (busy || portfolioSyncing || !requestedHistory)
                    val historyFailed = needsHistory && requestedHistory && !historyLoading
                    if (reviews.isNotEmpty() || preparingRecaps || historyLoading || historyFailed || archiveFailed)
                        item {
                            SettingsSection("Your year in Inzira") {
                                reviews.forEach { recap ->
                                    SettingsRow(
                                        Icons.AutoMirrored.Outlined.ShowChart,
                                        "Replay ${recap.year} recap",
                                        onClick = { openRecap?.invoke(recap.year) },
                                    )
                                }
                                if (preparingRecaps || historyLoading) {
                                    AppText(
                                        "Preparing your year in review…",
                                        Modifier.padding(16.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                } else if (historyFailed || archiveFailed) {
                                    AppText(
                                        "Year in review is unavailable.",
                                        Modifier.padding(horizontal = 16.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    SettingsRow(
                                        Icons.AutoMirrored.Outlined.ShowChart,
                                        "Load year in review",
                                        onClick = {
                                            requestedHistory = false
                                            recapRetry++
                                        },
                                    )
                                }
                            }
                        }
                }
                if (currentPage == "security" && !model.isGuest)
                    item {
                        SettingsSecuritySection(
                            model,
                            openSignInActivity,
                            onEnableSecure = { setupSecure = true },
                            onPasswords = { dialog = "passwords" },
                        )
                    }
                if (currentPage == "tools" && !model.isGuest)
                    item {
                        SettingsToolsSection(
                            model.busy,
                            openInvestmentTools,
                            openSimulator,
                            openEducation,
                            onReport = { dialog = "report" },
                            onFindPurchases = { ownerSection = "bonds" },
                        )
                    }
                if (currentPage == "help")
                    item {
                        SettingsAboutSection(openAbout, openIntroduction)
                    }
                if (currentPage == "help")
                    item {
                        SettingsSupportSection(
                            openIssueReport,
                            onContactSupport = { actions.openEmail(BrandContacts.SUPPORT) },
                        )
                    }
                if (currentPage == "help")
                    item {
                        SettingsLegalSection(openLegal)
                    }
                if (currentPage == "help")
                    item {
                        SettingsLinksSection(model.isGuest, model.origin, onOpenUrl = actions::openUrl)
                    }
                if (currentPage == "administration" && owner && !model.isGuest)
                    item {
                        SettingsAdministrationSection(
                            model.busy,
                            onAccounts = { loadOwner("accounts") },
                            onInvitations = { loadOwner("invitations") },
                        )
                    }
                if (currentPage == "account" && !model.isGuest)
                    item {
                        SettingsGuestDataSection(model.busy, onTransfer = model::reviewGuestMigration)
                    }
                if (currentPage == "account" && !model.isGuest)
                    item {
                        SettingsSessionSection(model.busy, openGuest, onSignOut = { dialog = "logout" })
                    }
            }
        }

        if (dialog == "investmentTarget") InvestmentTargetDialog(model) { dialog = null }

        if (setupSecure)
            SettingsSecureSignInDialog(
                model.unlockLabel,
                model.busy,
                password,
                onPasswordChange = { password = it.take(128) },
                onConfirm = {
                    model.enableSecureSignIn(password)
                    password = ""
                    setupSecure = false
                },
                onDismiss = {
                    setupSecure = false
                    password = ""
                },
            )

        if (dialog == "chartStyle")
            SettingsChartStyleDialog(
                chartStyle,
                onSelect = { value ->
                    changeChartStyle(value)
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
        if (dialog == "privacy" || dialog == "passwords")
            SettingsInformationDialog(
                if (dialog == "privacy") "PDF imports & your data" else "Passwords & AutoFill",
                if (dialog == "privacy")
                    "PDFs are read on your device. Saving a purchase uploads its PDF to your private Documents. Review the figures before confirming."
                else
                    "Your phone’s password manager can fill your login. Enable Password AutoFill in your phone’s settings to use saved passwords.\n\nSecure sign-in is separate: it lets you reopen this app with device authentication without typing your password.",
                onDismiss = { dialog = null },
            )
        if (dialog == "notifications") NotificationPreferencesDialog(model) { dialog = null }
        if (dialog == "report") PortfolioReportDialog(model) { dialog = null }
        PortfolioReportProgressDialog(model)
        if (dialog == "deleteAccount" && model.reportProgress == null)
            SettingsDeleteAccountDialog(
                email,
                model.busy,
                deletionPassword,
                onPasswordChange = { deletionPassword = it.take(128) },
                onExportReport = {
                    deletionPassword = ""
                    model.exportPortfolioReport(actions)
                },
                onConfirm = {
                    model.deleteAccount(deletionPassword)
                    deletionPassword = ""
                    dialog = null
                },
                onDismiss = {
                    dialog = null
                    deletionPassword = ""
                },
            )
        if (dialog == "logout")
            SettingsLogoutDialog(
                model.busy,
                onConfirm = {
                    dialog = null
                    model.logout()
                },
                onDismiss = { dialog = null },
            )

        SettingsRecordsSheet(
            model,
            ownerSection,
            administration,
            dismiss = { ownerSection = null },
            changePublisher = { publisherChange = it },
            openBond = openBond,
        )
    }
}

private fun settingsDestinationIcon(key: String) =
    when (key) {
        "privacy" -> Icons.Outlined.PrivacyTip
        "security" -> Icons.Outlined.Lock
        "appearance" -> Icons.Outlined.Language
        "investing" -> Icons.Outlined.AccountBalanceWallet
        "notifications" -> Icons.Outlined.Notifications
        "tools" -> Icons.Outlined.Calculate
        "administration" -> Icons.Outlined.ManageAccounts
        "account" -> Icons.Outlined.Person
        else -> Icons.Outlined.Info
    }
