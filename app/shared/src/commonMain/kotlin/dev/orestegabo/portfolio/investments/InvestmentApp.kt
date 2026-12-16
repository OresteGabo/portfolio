package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.orestegabo.portfolio.design.structCapitalColorScheme

// Keep saved route keys independent of user-facing labels.
private data class Destination(val route: AppDestination, val icon: ImageVector, val selectedIcon: ImageVector) {
    val label: String
        get() = route.label
}

private val destinations =
    listOf(
        Destination(AppDestination.PORTFOLIO, Icons.Outlined.Home, Icons.Filled.Home),
        Destination(AppDestination.CALENDAR, Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
        Destination(AppDestination.DOCUMENTS, Icons.Outlined.Description, Icons.Filled.Description),
        Destination(
            AppDestination.STOCKS,
            Icons.AutoMirrored.Outlined.TrendingUp,
            Icons.AutoMirrored.Filled.TrendingUp,
        ),
        Destination(AppDestination.SETTINGS, Icons.Outlined.Settings, Icons.Filled.Settings),
    )

private val purchaseRecordIdPattern = Regex("[A-Za-z0-9_-]{1,120}")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestmentApp(model: PortfolioModel) {
    val formBackDispatcher = remember { FormBackDispatcher() }
    val recapToday = rememberBondCalendarToday()
    val recapWorkspace = model.investmentRecapWorkspace
    val recapGoal = model.investmentGoal
    var recapYear by rememberSaveable(recapWorkspace) { mutableStateOf<Int?>(null) }
    var recapOpenedFromInbox by rememberSaveable(recapWorkspace) { mutableStateOf(false) }
    var presentedRecapYear by rememberSaveable(recapWorkspace) { mutableStateOf<Int?>(null) }
    var launchRecapRequested by remember(model) { mutableStateOf(false) }
    var launchRecap by remember(recapWorkspace) { mutableStateOf<InvestmentYearRecap?>(null) }
    var prepareRecapNotice by remember(recapWorkspace) { mutableStateOf(false) }
    var requestedNoticeHistory by remember(recapWorkspace, prepareRecapNotice) { mutableStateOf(false) }
    var chatRecapOpenRequested by rememberSaveable(recapWorkspace) { mutableStateOf(false) }
    var chatRecapPreview by remember(recapWorkspace, recapToday) { mutableStateOf<InvestmentYearRecap?>(null) }
    LaunchedEffect(model, recapWorkspace, recapGoal, recapToday.year, recapToday.month, model.viewingSavedPortfolio) {
        if (recapWorkspace != null) model.recordInvestmentRecapGoal(recapToday)
    }
    RecapNotificationEffect(model, recapToday)
    var privacyHintVisible by remember { mutableStateOf(false) }
    val privacyHintText = localized("To show numbers, turn off Hide numbers in Settings.")
    val showPrivacyHint: () -> Unit =
        remember(model, privacyHintText, model.numbersHidden) {
            fun() {
                if (model.numbersHidden && !model.locked) privacyHintVisible = true
            }
        }
    RefreshCapturedUi(privacyHintVisible)
    LaunchedEffect(model.numbersHidden, model.locked) {
        if (!model.numbersHidden || model.locked) privacyHintVisible = false
    }
    PublishHomeWidget(model)
    val selectionFeedback = LocalSelectionFeedback.current
    var notificationPurchase by remember { mutableStateOf<JsonRecord?>(null) }
    var notificationPanel by
        rememberSaveable(stateSaver = notificationPanelSaver) { mutableStateOf<NotificationPanel?>(null) }
    var securityNotificationId by rememberSaveable { mutableStateOf<String?>(null) }
    var showGuestChoice by rememberSaveable { mutableStateOf(false) }
    var issueReportSource by
        remember(model.user?.text("id"), model.isGuest, model.locked) { mutableStateOf<String?>(null) }
    var tab by rememberSaveable(stateSaver = appDestinationSaver) { mutableStateOf(AppDestination.PORTFOLIO) }
    var settingsPage by
        rememberSaveable(model.origin, model.user?.text("id"), model.guestPath) { mutableStateOf<String?>(null) }
    var settingsSearch by rememberSaveable(model.origin, model.user?.text("id"), model.guestPath) { mutableStateOf("") }
    var settingsSearchOpen by
        rememberSaveable(model.origin, model.user?.text("id"), model.guestPath) { mutableStateOf(false) }
    LaunchedEffect(tab, settingsPage) {
        if (tab != AppDestination.SETTINGS || settingsPage != "investing") {
            recapYear = null
            recapOpenedFromInbox = false
            launchRecapRequested = false
            launchRecap = null
        }
    }
    LaunchedEffect(tab, model.locked) {
        if (tab != AppDestination.SETTINGS || model.locked) {
            settingsSearchOpen = false
            settingsSearch = ""
        }
    }
    var documentSection by
        rememberSaveable(model.user?.text("id"), stateSaver = documentSectionSaver) {
            mutableStateOf(DocumentSection.LIBRARY)
        }
    var couponList by rememberSaveable { mutableStateOf(false) }
    var calendarFocus by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingIssueId by rememberSaveable { mutableStateOf<String?>(null) }
    var missingDocuments by rememberSaveable { mutableStateOf(false) }
    var pendingEntry by rememberSaveable { mutableStateOf(false) }
    var confirmationTarget by remember { mutableStateOf<JsonRecord?>(null) }
    var investmentHistory by rememberSaveable { mutableStateOf(false) }
    var detail by remember { mutableStateOf<JsonRecord?>(null) }
    var documentDetail by remember { mutableStateOf<JsonRecord?>(null) }
    var shareDetail by remember { mutableStateOf<JsonRecord?>(null) }
    var sharePurchaseDetail by remember(shareDetail) { mutableStateOf<JsonRecord?>(null) }
    var editor by remember { mutableStateOf<JsonRecord?>(null) }
    var equityEditor by remember { mutableStateOf<JsonRecord?>(null) }
    var shareOrderEditor by remember { mutableStateOf<JsonRecord?>(null) }
    var investmentTools by rememberSaveable { mutableStateOf(false) }
    var simulator by rememberSaveable { mutableStateOf(false) }
    var legalRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var legalHistory by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var education by rememberSaveable { mutableStateOf(false) }
    var importReview by remember(model) { mutableStateOf(model.currentImportReview()) }
    val actions = LocalNativeActions.current
    val engine = rememberInvestmentAppEngine(model)
    val shareUi = rememberSaveableStateHolder()
    val documentUi = rememberSaveableStateHolder()
    val calendarUi = rememberSaveableStateHolder()
    val calendarStateKey =
        "calendar:${model.origin}|${model.user?.text("id")}|${model.guestPath}|${model.guestViewRevision}"
    val couponsStateKey =
        "coupons:${model.origin}|${model.user?.text("id")}|${model.guestPath}|${model.guestViewRevision}"
    fun openCalendarAt(date: kotlinx.datetime.LocalDate?) {
        // A calendar destination must not remain hidden behind a read-only child route.
        // Active forms keep their current screen/draft; the selected calendar waits underneath.
        val editing =
            editor != null ||
                equityEditor != null ||
                shareOrderEditor != null ||
                pendingEntry ||
                model.applicationBidForm != null ||
                model.backupRequested ||
                model.cashLedgerRequested ||
                model.guestMigration != null ||
                notificationPanel == NotificationPanel.TARGET
        if (!editing) {
            detail = null
            shareDetail = null
            sharePurchaseDetail = null
            documentDetail = null
            couponList = false
            investmentHistory = false
            missingDocuments = false
            simulator = false
            investmentTools = false
            education = false
            legalRoute = null
            legalHistory = emptyList()
            notificationPanel = null
            securityNotificationId = null
            model.closeDocumentPreview()
        }
        calendarUi.removeState(calendarStateKey)
        calendarFocus = date?.toString()
        tab = AppDestination.CALENDAR
    }
    HomeWidgetRouteEffects(model, ::openCalendarAt, showPrivacyHint)
    val preferences = rememberServerSettings()
    var showImportHint by rememberSaveable { mutableStateOf(!preferences.readImportHintDismissed()) }
    var introductionRequested by rememberSaveable {
        mutableStateOf(!preferences.readOnboardingCompleted() && !model.locked && !model.isGuest)
    }
    var brandIntroRequested by rememberSaveable {
        mutableStateOf(introductionRequested && !preferences.readBrandIntroCompleted())
    }
    var replayIntroduction by rememberSaveable { mutableStateOf(false) }
    fun finishIntroduction() {
        preferences.writeOnboardingCompleted(true)
        introductionRequested = false
        replayIntroduction = false
    }
    LaunchedEffect(model.user) {
        // Existing device-protected sessions can bypass the tour at unlock. A session arriving
        // while the user is reading it must not interrupt the tour or mark it completed.
        if (model.user != null && !introductionRequested && !replayIntroduction) finishIntroduction()
    }
    fun openGuestSettings() {
        detail = null
        shareDetail = null
        documentDetail = null
        editor = null
        equityEditor = null
        shareOrderEditor = null
        couponList = false
        investmentHistory = false
        simulator = false
        investmentTools = false
        education = false
        model.closeDocumentPreview()
        tab = AppDestination.SETTINGS
    }
    fun openNotificationInbox() {
        tab = AppDestination.NOTIFICATIONS
        notificationPanel = null
        securityNotificationId = null
        legalRoute = null
        legalHistory = emptyList()
        missingDocuments = false
        pendingEntry = false
        couponList = false
        investmentHistory = false
        documentDetail = null
        detail = null
        shareDetail = null
        editor = null
        equityEditor = null
        shareOrderEditor = null
        simulator = false
        investmentTools = false
        education = false
        model.closeDocumentPreview()
    }
    val systemDark = isSystemInDarkTheme()
    var theme by
        rememberSaveable(stateSaver = uiThemeModeSaver) {
            mutableStateOf(UiThemeMode.fromWireOrNull(preferences.readTheme()) ?: UiThemeMode.SYSTEM)
        }
    var chartStyle by
        rememberSaveable(stateSaver = portfolioChartStyleSaver) {
            mutableStateOf(PortfolioChartStyle.fromWireOrNull(preferences.readChartStyle()) ?: PortfolioChartStyle.AREA)
        }
    RefreshCapturedUi(tab.routeKey, AppLanguage.code, theme.wireValue, chartStyle.wireValue, legalRoute)
    val dark =
        when (theme) {
            UiThemeMode.LIGHT -> false
            UiThemeMode.DARK -> true
            UiThemeMode.SYSTEM -> systemDark
        }
    AccountPlatformEffects(model)
    NotificationRouteEffects(model, tab.routeKey, ::openNotificationInbox)
    LaunchedEffect(model.user, model.sessionState, model.guestViewRevision) {
        if (model.user == null) {
            couponList = false
            documentDetail = null
            notificationPurchase = null
            notificationPanel = null
            securityNotificationId = null
            missingDocuments = false
            pendingIssueId = null
            pendingEntry = false
            confirmationTarget = null
            calendarFocus = null
            investmentHistory = false
            tab = AppDestination.PORTFOLIO
            detail = null
            shareDetail = null
            editor = null
            equityEditor = null
            shareOrderEditor = null
            importReview = null
            simulator = false
            investmentTools = false
            education = false
        }
    }
    NoticeLifetimeEffects(model)
    fun showImportConversation() {
        tab = AppDestination.DOCUMENTS
        documentSection = DocumentSection.IMPORT
        notificationPanel = null
        missingDocuments = false
        investmentHistory = false
        couponList = false
        documentDetail = null
        editor = null
        equityEditor = null
        shareOrderEditor = null
        detail = null
        shareDetail = null
        pendingEntry = false
        simulator = false
        education = false
    }
    fun imported(review: JsonRecord) {
        importReview = review
        showImportConversation()
    }

    fun openRecapChat(openPlayer: Boolean) {
        openNotificationInbox()
        showImportConversation()
        chatRecapOpenRequested = openPlayer
    }

    val previewNoticeYear = model.currentRecapPreviewNotification?.let(::recapPreviewNotificationYear)
    val inImportChat = tab == AppDestination.DOCUMENTS && documentSection == DocumentSection.IMPORT
    val recapHistoryAvailable = model.investmentRecapHistoryAvailable
    var requestedChatRecapHistory by remember(recapWorkspace, inImportChat, previewNoticeYear) { mutableStateOf(false) }
    LaunchedEffect(
        prepareRecapNotice,
        recapWorkspace,
        recapToday,
        recapHistoryAvailable,
        model.busy,
        model.portfolioSyncing,
        model.viewingSavedPortfolio,
    ) {
        val workspace = recapWorkspace ?: return@LaunchedEffect
        if (!prepareRecapNotice || model.locked || model.busy || model.portfolioSyncing) return@LaunchedEffect
        if (!recapHistoryAvailable && !model.viewingSavedPortfolio && !requestedNoticeHistory) {
            requestedNoticeHistory = true
            model.loadInvestmentRecapHistory()
            return@LaunchedEffect
        }
        val preview = model.prepareRecapPreviewNotice(recapToday)
        if (recapWorkspace != model.investmentRecapWorkspace || model.locked) return@LaunchedEffect
        prepareRecapNotice = false
        if (preview != null) {
            chatRecapPreview = preview
            openRecapChat(openPlayer = false)
            LocalRecapAlertBridge.post(workspace, recapToday.year)
        } else {
            model.message = "Year in review is unavailable."
        }
    }

    LaunchedEffect(
        inImportChat,
        recapWorkspace,
        recapToday,
        previewNoticeYear,
        recapHistoryAvailable,
        model.busy,
        model.portfolioSyncing,
        model.viewingSavedPortfolio,
    ) {
        if (!inImportChat || previewNoticeYear != recapToday.year || recapWorkspace == null) return@LaunchedEffect
        if (model.locked || model.busy || model.portfolioSyncing || model.viewingSavedPortfolio) return@LaunchedEffect
        if (recapHistoryAvailable) {
            if (chatRecapPreview == null) chatRecapPreview = model.previewInvestmentRecap(recapToday)
        } else if (!requestedChatRecapHistory) {
            requestedChatRecapHistory = true
            model.loadInvestmentRecapHistory()
        }
    }

    val recapTap = LocalRecapAlertBridge.pendingTap
    val recapChatAvailable =
        !model.locked &&
            !model.busy &&
            !introductionRequested &&
            !brandIntroRequested &&
            importReview == null &&
            editor == null &&
            equityEditor == null &&
            shareOrderEditor == null &&
            !pendingEntry &&
            model.documentPreview == null &&
            NativePdfInbox.pending == null
    LaunchedEffect(
        recapTap,
        recapWorkspace,
        recapToday.year,
        previewNoticeYear,
        model.investmentRecaps,
        recapChatAvailable,
    ) {
        val workspace = recapWorkspace ?: return@LaunchedEffect
        if (recapTap == null || !recapChatAvailable || model.investmentRecaps == null) return@LaunchedEffect
        val tap = LocalRecapAlertBridge.takeTap(workspace) ?: return@LaunchedEffect
        val notice = model.currentRecapPreviewNotification
        if (tap.year != recapToday.year || notice == null || recapPreviewNotificationYear(notice) != tap.year) {
            return@LaunchedEffect
        }
        if (model.viewingSavedPortfolio && chatRecapPreview == null) {
            model.message = "Year in review is unavailable."
            return@LaunchedEffect
        }
        openRecapChat(openPlayer = true)
    }

    val chatRecap =
        if (previewNoticeYear != null || prepareRecapNotice) {
            chatRecapPreview?.takeIf { it.year == previewNoticeYear }
        } else {
            model.investmentRecaps?.recaps?.firstOrNull()
        }
    LaunchedEffect(inImportChat, chatRecap, previewNoticeYear, model.locked) {
        if (inImportChat && chatRecap != null && previewNoticeYear == recapToday.year && !model.locked) {
            println("Inzira recap visible in chat")
        }
    }
    fun beginDocumentImport() {
        if (model.isGuest) {
            model.selectGuestPdf(actions, engine)
            return
        }
        confirmationTarget = null
        model.importPurchasePdf(actions, engine, completed = ::imported)
    }
    LaunchedEffect(
        NativeAppActions.pending,
        model.user,
        model.isGuest,
        model.portfolioReady,
        model.portfolioSyncing,
        model.locked,
        model.busy,
        introductionRequested,
        brandIntroRequested,
        importReview,
        editor,
        equityEditor,
        shareOrderEditor,
        pendingEntry,
        model.documentPreview,
        recapWorkspace,
    ) {
        val requested = NativeAppActions.pending
        val ready = model.user != null || (model.isGuest && !model.sampleGuest && model.portfolioReady)
        val recapReady =
            when (requested) {
                "preview-recap",
                "prepare-recap-preview" -> !model.portfolioSyncing && recapWorkspace != null
                else -> true
            }
        if (
            requested != null &&
                ready &&
                recapReady &&
                !model.locked &&
                !model.busy &&
                !introductionRequested &&
                !brandIntroRequested &&
                importReview == null &&
                editor == null &&
                equityEditor == null &&
                shareOrderEditor == null &&
                !pendingEntry &&
                model.documentPreview == null &&
                NativePdfInbox.pending == null
        ) {
            NativeAppActions.take()
            openNotificationInbox() // Close nested screens before selecting a new destination.
            when (requested) {
                "calendar" -> openCalendarAt(bondSubscriptionDate(kotlin.time.Clock.System.now()))
                "add-purchase" -> {
                    tab = AppDestination.PORTFOLIO
                    editor = JsonRecord()
                }
                "import-pdf" -> {
                    showImportConversation()
                    beginDocumentImport()
                }
                "preview-recap" -> {
                    tab = AppDestination.SETTINGS
                    settingsPage = "investing"
                    launchRecapRequested = true
                }
                "prepare-recap-preview" -> {
                    showImportConversation()
                    prepareRecapNotice = true
                }
            }
        }
    }
    var handledImportSelection by remember(model) { mutableIntStateOf(model.importSelectionRevision) }
    LaunchedEffect(model.importSelectionRevision) {
        if (model.importSelectionRevision != handledImportSelection) {
            handledImportSelection = model.importSelectionRevision
            showImportConversation()
        }
    }
    LaunchedEffect(model.activeImportReceipt()?.state, importReview) {
        if (
            model.activeImportReceipt()?.state in listOf(ImportState.SAVED, ImportState.EXISTS) && importReview != null
        ) {
            model.discardImportedPdf(importReview!!)
            importReview = null
            confirmationTarget = null
        }
    }
    fun uploadPendingPurchase(purchase: JsonRecord) =
        model.importPurchasePdf(actions, engine, bondOnly = true, targetPurchaseId = purchase.text("id")) { review ->
            confirmationTarget = purchase.takeUnless { review.documentKind == InvestmentDocumentKind.STATEMENT }
            imported(review)
        }
    val incomingPdf = NativePdfInbox.pending
    LaunchedEffect(
        incomingPdf?.id,
        NativePdfInbox.requiresPreparation,
        model.user?.text("id"),
        model.locked,
        model.busy,
        introductionRequested,
        importReview,
        editor,
        equityEditor,
        shareOrderEditor,
        pendingEntry,
        legalRoute,
        model.documentPreview,
    ) {
        if (
            incomingPdf != null &&
                !NativePdfInbox.requiresPreparation &&
                model.user != null &&
                !model.locked &&
                !model.busy &&
                !introductionRequested &&
                model.documentPreview == null &&
                importReview == null &&
                editor == null &&
                equityEditor == null &&
                shareOrderEditor == null &&
                !pendingEntry &&
                legalRoute == null
        ) {
            NativePdfInbox.take(incomingPdf.id)?.let { received ->
                confirmationTarget = null
                model.importPurchasePdf(ReceivedPdfActions(actions, received.bytes, received.fileName), engine) { review
                    ->
                    notificationPanel = null
                    imported(review)
                }
            }
        }
    }
    LaunchedEffect(NativePdfInbox.pending?.id, NativePdfInbox.requiresPreparation, model.isGuest, model.busy) {
        val incoming = NativePdfInbox.pending
        if (
            !NativePdfInbox.requiresPreparation &&
                model.isGuest &&
                !model.sampleGuest &&
                !model.busy &&
                model.guestImport?.review == null &&
                model.guestImport?.previewBytes == null &&
                incoming != null &&
                model.portfolioReady
        ) {
            NativePdfInbox.take(incoming.id)?.let {
                model.selectGuestPdf(ReceivedPdfActions(actions, it.bytes, it.fileName), engine)
            }
        }
    }
    LaunchedEffect(notificationPurchase, model.busy) {
        val purchase = notificationPurchase
        if (purchase != null && !model.busy) {
            notificationPurchase = null
            if (purchase.text("status") == "submitted") uploadPendingPurchase(purchase) else detail = purchase
        }
    }
    fun uploadShareOrderContract(order: JsonRecord) =
        model.importPurchasePdf(
            actions,
            engine,
            targetPurchaseId = order.text("id").takeIf { it.isNotBlank() }?.let { "share-order:$it" },
            completed = ::imported,
        )
    fun uploadMissing(item: JsonRecord) =
        model.importPurchasePdf(actions, engine, bondOnly = item.text("kind") == "bond", expectedStatement = item) {
            review ->
            confirmationTarget = null
            imported(review)
        }
    fun openArchivedRecap(year: Int, fromInbox: Boolean = false) {
        if (model.locked || model.investmentRecaps?.recaps?.any { it.year == year } != true) {
            model.message = "Year in review is unavailable."
            return
        }
        tab = AppDestination.SETTINGS
        settingsPage = "investing"
        launchRecapRequested = false
        launchRecap = null
        recapOpenedFromInbox = fromInbox
        recapYear = year
        presentedRecapYear = maxOf(year, presentedRecapYear ?: Int.MIN_VALUE)
        model.markInvestmentRecapPresented(year)
    }

    fun openNotification(item: JsonRecord) {
        when (notificationDestination(item)) {
            NotificationDestination.CALENDAR -> openCalendarAt(calendarDate(item.text("dueDate")))
            NotificationDestination.PURCHASE ->
                model.action {
                    val result = model.readPurchase(item.text("purchaseId"))
                    notificationPurchase = result.getJSONObject("purchase")
                }
            NotificationDestination.DOCUMENT ->
                model.action {
                    val row = model.readStatementItem(item.text("statementId"))
                    if (row == null) model.message = "This document reminder has already been resolved."
                    else model.showStatementRecordReview(row)
                }
            NotificationDestination.ISSUANCE ->
                model.openDocumentPreview(
                    JsonRecord()
                        .put("id", item.text("documentId"))
                        .put("downloadUrl", "/api/bonds/documents/${item.text("documentId")}")
                        .put("label", "Bond issuance results"),
                )
            NotificationDestination.SECURITY -> {
                securityNotificationId = item.text("id")
                notificationPanel = NotificationPanel.SECURITY
            }
            NotificationDestination.TARGET -> notificationPanel = NotificationPanel.TARGET
            NotificationDestination.REPORT -> notificationPanel = NotificationPanel.REPORT
            NotificationDestination.RECAP ->
                recapNotificationYear(item)?.let { openArchivedRecap(it, fromInbox = true) }
            NotificationDestination.RECAP_PREVIEW ->
                if (recapPreviewNotificationYear(item) == previewNoticeYear && previewNoticeYear == recapToday.year) {
                    openRecapChat(openPlayer = true)
                }
            null -> Unit
        }
    }
    fun openImportedPurchase(id: String) {
        // Resolve inside the action: a document link can outlive the currently loaded purchase preview.
        model.action {
            require(purchaseRecordIdPattern.matches(id)) { "Check the purchase details." }
            val row =
                model.purchases.firstOrNull { it.text("id") == id } ?: model.readPurchase(id).optJSONObject("purchase")
            require(row != null) { "Check the purchase details." }
            detail = row
        }
    }
    val colors = structCapitalColorScheme(dark)
    CompositionLocalProvider(
        LocalFormBackDispatcher provides formBackDispatcher,
        LocalChartStyle provides chartStyle.wireValue,
        LocalNumbersHidden provides model.numbersConcealed,
        LocalHiddenNumbersHint provides showPrivacyHint.takeIf { model.numbersHidden },
    ) {
        MaterialTheme(colorScheme = colors, typography = Typography()) {
            if (incomingPdf != null && NativePdfInbox.requiresPreparation) {
                PlatformSystemBarAppearance(dark)
                PdfImportPreparationScreen(
                    incomingPdf,
                    continueImport = { NativePdfInbox.continueImport(incomingPdf.id) },
                    cancel = { NativePdfInbox.dismiss() },
                )
                return@MaterialTheme
            }
            if (showGuestChoice)
                GuestEntryDialog(
                    close = { showGuestChoice = false },
                    choose = { path ->
                        if (model.enterGuest(path)) {
                            showGuestChoice = false
                            finishIntroduction()
                            tab = AppDestination.PORTFOLIO
                        }
                    },
                )
            if (shouldShowIntroduction(introductionRequested, model.locked)) {
                PlatformSystemBarAppearance(dark)
                OnboardingScreen(
                    replay = replayIntroduction,
                    animateBrand = brandIntroRequested,
                    brandFinished = {
                        preferences.writeBrandIntroCompleted(true)
                        brandIntroRequested = false
                    },
                    continueAsGuest = if (model.user == null) ({ showGuestChoice = true }) else null,
                    finish = {
                        finishIntroduction()
                        model.startAccountSession()
                    },
                )
                return@MaterialTheme
            }
            val guestImportActive =
                model.isGuest && (model.guestImport?.review != null || model.guestImport?.previewBytes != null)
            val childScreen =
                model.applicationBidForm != null ||
                    model.cashLedgerRequested ||
                    model.backupRequested ||
                    model.guestMigration != null ||
                    guestImportActive ||
                    couponList ||
                    documentDetail != null ||
                    model.documentPreview != null ||
                    notificationPanel == NotificationPanel.SECURITY ||
                    legalRoute != null ||
                    missingDocuments ||
                    pendingEntry ||
                    investmentHistory ||
                    detail != null ||
                    shareDetail != null ||
                    editor != null ||
                    equityEditor != null ||
                    shareOrderEditor != null ||
                    simulator ||
                    investmentTools ||
                    education
            val activeRecap = launchRecap ?: model.investmentRecaps?.recaps?.firstOrNull { it.year == recapYear }
            if (
                activeRecap != null &&
                    !childScreen &&
                    !model.locked &&
                    !showGuestChoice &&
                    tab == AppDestination.SETTINGS &&
                    settingsPage == "investing"
            ) {
                val closeRecap = {
                    recapYear = null
                    launchRecap = null
                    if (recapOpenedFromInbox) {
                        recapOpenedFromInbox = false
                        settingsPage = null
                        openNotificationInbox()
                    }
                }
                if (launchRecap != null) {
                    LaunchedEffect(activeRecap) { println("Inzira recap ready for playback") }
                }
                PlatformSystemBarAppearance(dark)
                PlatformBackHandler(true, closeRecap)
                InvestmentYearRecapScreen(
                    activeRecap,
                    onClose = closeRecap,
                    yearToDate = launchRecap != null && activeRecap.year == recapToday.year,
                )
                return@MaterialTheme
            }
            val settingsNested = tab == AppDestination.SETTINGS && settingsPage != null
            val settingsHome =
                tab == AppDestination.SETTINGS &&
                    !childScreen &&
                    settingsPage == null &&
                    !model.locked &&
                    (model.user != null || model.isGuest)
            val settingsSearching = settingsHome && settingsSearchOpen
            fun closeSettingsSearch() {
                settingsSearchOpen = false
                settingsSearch = ""
            }
            val nested = childScreen || settingsNested || tab == AppDestination.NOTIFICATIONS
            val documentsHome =
                (model.user != null || model.isGuest) && !model.locked && !nested && tab == AppDestination.DOCUMENTS
            val importChat = !model.isGuest && documentsHome && documentSection == DocumentSection.IMPORT
            val navigateBack = {
                if (settingsSearching) {
                    closeSettingsSearch()
                } else if (model.applicationBidForm != null) {
                    model.closeApplicationBid()
                } else if (model.cashLedgerRequested) {
                    model.cashLedgerRequested = false
                } else if (model.backupRequested) {
                    model.backupRequested = false
                } else if (model.guestMigration != null) {
                    if (model.guestMigration?.preview != null) {
                        model.guestMigration?.closePreview()
                        Unit
                    } else model.closeGuestMigration()
                } else if (guestImportActive) {
                    if (model.guestImport?.previewBytes != null) model.guestImport.closePreview()
                    else model.cancelGuestImport()
                } else if (model.documentPreview != null) {
                    model.closeDocumentPreview()
                } else if (importChat) {
                    documentSection = DocumentSection.LIBRARY
                } else if (notificationPanel == NotificationPanel.SECURITY) {
                    notificationPanel = null
                    securityNotificationId = null
                } else if (legalRoute != null) {
                    legalRoute = legalHistory.lastOrNull()
                    legalHistory = legalHistory.dropLast(1)
                } else if (equityEditor != null && sharePurchaseDetail != null) {
                    equityEditor = null
                } else if ((shareOrderEditor != null || equityEditor != null) && shareDetail != null) {
                    shareOrderEditor = null
                    equityEditor = null
                } else if (sharePurchaseDetail != null) {
                    sharePurchaseDetail = null
                } else if (
                    couponList &&
                        detail == null &&
                        shareDetail == null &&
                        editor == null &&
                        equityEditor == null &&
                        shareOrderEditor == null &&
                        model.documentPreview == null
                ) {
                    couponList = false
                } else if (
                    documentDetail != null &&
                        detail == null &&
                        shareDetail == null &&
                        editor == null &&
                        equityEditor == null &&
                        shareOrderEditor == null
                ) {
                    documentDetail = null
                } else if (settingsNested && !childScreen) {
                    settingsPage = null
                } else if (tab == AppDestination.NOTIFICATIONS && !childScreen) {
                    tab = AppDestination.PORTFOLIO
                } else {
                    if (
                        detail == null &&
                            shareDetail == null &&
                            editor == null &&
                            equityEditor == null &&
                            shareOrderEditor == null &&
                            importReview == null &&
                            !pendingEntry &&
                            !simulator &&
                            !investmentTools &&
                            !education
                    )
                        investmentHistory = false
                    missingDocuments = false
                    detail = null
                    shareDetail = null
                    editor = null
                    equityEditor = null
                    shareOrderEditor = null
                    pendingEntry = false
                    simulator = false
                    investmentTools = false
                    education = false
                }
            }
            val back: () -> Unit = { formBackDispatcher.dispatch(navigateBack) }
            if (model.user != null && !model.locked) {
                StatementReconciliationDialog(model, ::uploadMissing)
                when (notificationPanel) {
                    NotificationPanel.REPORT -> PortfolioReportDialog(model) { notificationPanel = null }
                    NotificationPanel.PREFERENCES -> NotificationPreferencesDialog(model) { notificationPanel = null }
                    NotificationPanel.SECURITY,
                    NotificationPanel.TARGET,
                    null -> Unit
                }
                if (tab != AppDestination.SETTINGS) PortfolioReportProgressDialog(model)
            }
            val screenTitle =
                when {
                    model.applicationBidForm != null -> "Record bid"
                    model.cashLedgerRequested -> "Cash & transactions"
                    model.backupRequested -> "Encrypted backup"
                    model.guestMigration != null -> "Transfer Guest Data"
                    model.documentPreview != null -> model.documentPreview!!.title
                    notificationPanel == NotificationPanel.SECURITY -> "Sign-in activity"
                    legalRoute != null -> legalTitle(legalRoute!!)
                    missingDocuments -> "Missing documents"
                    pendingEntry -> "Pending purchase"
                    editor != null -> if (editor!!.text("id").isBlank()) "Add bond" else "Edit bond"
                    shareOrderEditor != null -> "Pending share order"
                    equityEditor != null -> if (equityEditor!!.text("id").isBlank()) "Add shares" else "Edit shares"
                    investmentTools -> "Investment outlook"
                    simulator -> "Simulator"
                    education -> "Learn"
                    detail != null -> "Bond details"
                    sharePurchaseDetail != null -> "Share purchase"
                    shareDetail != null -> "Share details"
                    documentDetail != null -> "Document details"
                    couponList -> "Coupons"
                    investmentHistory -> "All investments"
                    model.user == null && !model.isGuest -> "Inzira"
                    tab == AppDestination.SETTINGS ->
                        settingsDestinations(
                                model.isGuest,
                                model.user?.optBoolean("isOwner") == true,
                                model.isGuest && !model.sampleGuest,
                                HomeWidgetBridge.available,
                                NativePushBridge.available,
                                model.canDeleteAccount,
                                model.secureSignInEnabled,
                            )
                            .firstOrNull { it.key == settingsPage }
                            ?.title ?: "Settings"
                    else -> destinations.firstOrNull { it.route == tab }?.label ?: tab.label
                }
            var supportMenuOpen by remember(screenTitle) { mutableStateOf(false) }
            val portfolioHome =
                (model.user != null || model.isGuest) && !model.locked && !nested && tab == AppDestination.PORTFOLIO
            model.pdfImportProgress
                ?.takeIf { model.user != null && !model.locked && model.activeImportId == null }
                ?.let { progress ->
                    PdfImportProgressDialog(progress, model::cancelPdfImport)
                }
            PlatformSystemBarAppearance(dark)
            PlatformBackHandler(nested || importChat || settingsSearching, back)
            val investmentDetailsVisible =
                ((shareDetail != null && screenTitle in listOf("Share details", "Share purchase")) ||
                    (detail != null && screenTitle == "Bond details")) &&
                    model.documentPreview == null &&
                    !model.locked &&
                    (model.user != null || model.isGuest) &&
                    !guestImportActive
            // Financial editors stay in this protected scene and must draw after the scaffold.
            InvestmentDetailsBackdrop(enabled = investmentDetailsVisible) {
                Scaffold(
                    modifier = if (issueReportSource != null) Modifier.clearAndSetSemantics {} else Modifier,
                    containerColor =
                        if (investmentDetailsVisible) Color.Transparent else MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets =
                        if (portfolioHome) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                        else ScaffoldDefaults.contentWindowInsets,
                    topBar = {
                        if (!portfolioHome && (model.user != null || model.isGuest || model.locked || nested))
                            TopAppBar(
                                expandedHeight =
                                    if (settingsSearching)
                                        with(LocalDensity.current) {
                                            (MaterialTheme.typography.bodyLarge.lineHeight.toDp() + 16.dp)
                                                .coerceAtLeast(TopAppBarDefaults.TopAppBarExpandedHeight)
                                        }
                                    else TopAppBarDefaults.TopAppBarExpandedHeight,
                                title = {
                                    if (settingsSearching) SettingsToolbarSearch(settingsSearch) { settingsSearch = it }
                                    else if (documentsHome)
                                        DocumentHeader(documentSection.wireValue, model.user?.text("email").orEmpty())
                                    else if (model.documentPreview != null)
                                        FinancialText(
                                            screenTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    else
                                        AppText(
                                            screenTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                },
                                navigationIcon = {
                                    if (settingsSearching)
                                        IconButton(onClick = ::closeSettingsSearch) {
                                            AppIcon(Icons.AutoMirrored.Filled.ArrowBack, "Close search")
                                        }
                                    else if (nested || importChat)
                                        IconButton(enabled = !model.isGuest || !model.busy, onClick = back) {
                                            AppIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                                        }
                                    else if (!model.locked)
                                        StructMark(Modifier.padding(start = 16.dp, end = 4.dp).size(40.dp))
                                },
                                actions = {
                                    if (!settingsSearching) {
                                        if (settingsHome)
                                            IconButton(onClick = { settingsSearchOpen = true }) {
                                                AppIcon(Icons.Outlined.Search, "Search settings")
                                            }
                                        if (!model.locked && model.user != null) SavedPortfolioStatus(model)
                                        if (
                                            model.documentPreview?.source?.text("category") == "Statement" &&
                                                !model.locked
                                        )
                                            IconButton(
                                                enabled = !model.busy,
                                                onClick = {
                                                    model.showStatementDocumentReview(
                                                        model.documentPreview!!.source.text("id"),
                                                    )
                                                },
                                            ) {
                                                AppIcon(Icons.Outlined.FactCheck, "Review statement records")
                                            }
                                        model.documentPreview
                                            ?.source
                                            ?.takeIf { it.text("category") == BOND_APPLICATION_CATEGORY }
                                            ?.let { source ->
                                                val form =
                                                    model.documents.firstOrNull { it.text("id") == source.text("id") }
                                                        ?: source
                                                if (mayUploadBondApplication(model.user) && !model.locked)
                                                    IconButton(
                                                        enabled = !model.busy,
                                                        onClick = {
                                                            model.refreshBondApplicationForm(form)
                                                        },
                                                    ) {
                                                        AppIcon(Icons.Outlined.Refresh, "Refresh form data")
                                                    }
                                                val issue =
                                                    model.calendar.firstOrNull {
                                                        it.text("id") ==
                                                            form.optJSONObject("applicationForm")?.text("calendarId")
                                                    }
                                                if (
                                                    issue != null &&
                                                        applicationBidAllowed(
                                                            form,
                                                            issue,
                                                            bondSubscriptionDate(kotlin.time.Clock.System.now()),
                                                        )
                                                ) {
                                                    TextButton(
                                                        enabled = !model.busy,
                                                        onClick = { model.startApplicationBid(form) },
                                                    ) {
                                                        AppText("Record bid")
                                                    }
                                                }
                                            }
                                        if (model.documentPreview?.bytes != null)
                                            IconButton(
                                                enabled = !model.busy,
                                                onClick = {
                                                    val preview = model.documentPreview!!
                                                    model.documentAction {
                                                        actions.sharePdf(preview.fileName, preview.bytes!!)
                                                    }
                                                },
                                            ) {
                                                AppIcon(Icons.Outlined.Share, "Share PDF")
                                            }
                                        else if (documentsHome && !model.isGuest) {
                                            TextButton(
                                                onClick = {
                                                    documentSection =
                                                        if (documentSection == DocumentSection.IMPORT)
                                                            DocumentSection.LIBRARY
                                                        else DocumentSection.IMPORT
                                                    selectionFeedback()
                                                },
                                            ) {
                                                AppText(
                                                    if (documentSection == DocumentSection.IMPORT) "Library"
                                                    else "Chat",
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                            }
                                        } else if (
                                            tab == AppDestination.CALENDAR &&
                                                !childScreen &&
                                                (model.user != null || model.isGuest) &&
                                                !model.locked
                                        ) {
                                            TextButton(
                                                modifier =
                                                    Modifier.semantics {
                                                        contentDescription = localized("View yearly coupons")
                                                    },
                                                onClick = {
                                                    calendarUi.removeState(couponsStateKey)
                                                    couponList = true
                                                },
                                            ) {
                                                AppText("Coupons", style = MaterialTheme.typography.labelLarge)
                                            }
                                        } else if (
                                            tab == AppDestination.NOTIFICATIONS &&
                                                !childScreen &&
                                                model.user != null &&
                                                !model.locked
                                        ) {
                                            IconButton(
                                                onClick = { notificationPanel = NotificationPanel.PREFERENCES },
                                            ) {
                                                AppIcon(Icons.Outlined.Tune, "Notification preferences")
                                            }
                                        }
                                        if (!model.locked)
                                            Box {
                                                IconButton(onClick = { supportMenuOpen = true }) {
                                                    AppIcon(Icons.Outlined.MoreVert, "More options")
                                                }
                                                DropdownMenu(
                                                    expanded = supportMenuOpen,
                                                    onDismissRequest = { supportMenuOpen = false },
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { AppText("Report a problem") },
                                                        onClick = {
                                                            supportMenuOpen = false
                                                            issueReportSource =
                                                                issueReportScreenName(
                                                                    screenTitle,
                                                                    model.documentPreview != null,
                                                                )
                                                        },
                                                    )
                                                }
                                            }
                                    }
                                },
                                colors =
                                    TopAppBarDefaults.topAppBarColors(
                                        containerColor =
                                            if (investmentDetailsVisible) Color.Transparent
                                            else MaterialTheme.colorScheme.background,
                                        scrolledContainerColor =
                                            if (investmentDetailsVisible) Color.Transparent
                                            else MaterialTheme.colorScheme.background,
                                    ),
                            )
                    },
                    floatingActionButton = {
                        if (documentsHome && documentSection == DocumentSection.LIBRARY && !model.sampleGuest)
                            ExtendedFloatingActionButton(
                                onClick = {
                                    if (
                                        importReview != null ||
                                            model.activeImportReceipt()?.state in
                                                listOf(ImportState.READING, ImportState.SAVING)
                                    ) {
                                        showImportConversation()
                                    } else beginDocumentImport()
                                },
                                modifier = Modifier.semantics { contentDescription = localized("Add document") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = { AppIcon(Icons.Filled.Add, null) },
                                text = { AppText("Add document") },
                            )
                        else if (
                            (model.user != null || model.isGuest) &&
                                !model.sampleGuest &&
                                !model.locked &&
                                !nested &&
                                tab == AppDestination.PORTFOLIO
                        )
                            ExtendedFloatingActionButton(
                                onClick = {
                                    if (
                                        importReview != null ||
                                            model.activeImportReceipt()?.state in
                                                listOf(ImportState.READING, ImportState.SAVING)
                                    ) {
                                        tab = AppDestination.DOCUMENTS
                                        documentSection = DocumentSection.IMPORT
                                    } else beginDocumentImport()
                                },
                                modifier = Modifier.semantics { contentDescription = localized("Add purchase") },
                                icon = { AppIcon(Icons.Filled.Add, null) },
                                text = { AppText("Add purchase") },
                            )
                    },
                    bottomBar = {
                        if (
                            (model.user != null || model.isGuest) &&
                                !model.locked &&
                                !nested &&
                                !importChat &&
                                !(model.isGuest &&
                                    (model.guestImport?.review != null || model.guestImport?.previewBytes != null))
                        )
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                destinations.forEach { destination ->
                                    val selected = tab == destination.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (!selected) {
                                                tab = destination.route
                                                if (destination.route == AppDestination.DOCUMENTS)
                                                    documentSection = DocumentSection.LIBRARY
                                                if (destination.route == AppDestination.CALENDAR) openCalendarAt(null)
                                                selectionFeedback()
                                            }
                                        },
                                        icon = {
                                            AppIcon(
                                                if (selected) destination.selectedIcon else destination.icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        },
                                        label = {
                                            AppText(destination.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        },
                                        colors =
                                            NavigationBarItemDefaults.colors(
                                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                            ),
                                    )
                                }
                            }
                    },
                ) { padding ->
                    // Scaffold padding already accounts for the bars; the IME must only add its remaining inset.
                    Column(
                        Modifier.fillMaxSize()
                            .padding(padding)
                            .consumeWindowInsets(padding)
                            .imePadding()
                            .portfolioStatusBarFade(portfolioHome),
                    ) {
                        if (!portfolioHome) {
                            AppLoadingLine(model.busy && !model.viewingSavedPortfolio)
                            if (model.documentPreview == null || model.documentPreview?.bytes != null)
                                model.error?.let { Notice(it, true) { model.error = null } }
                            model.message?.let { Notice(it, false) { model.message = null } }
                        }
                        NativePdfInbox.error?.let { Notice(it, true, NativePdfInbox::dismissError) }
                        if (NativePdfInbox.pending != null)
                            Notice(
                                if (model.isGuest)
                                    "PDF received. Switch to your personal workspace or finish your current action to import it privately."
                                else if (model.user == null || model.locked)
                                    "PDF received. Sign in or unlock to review and import it."
                                else "PDF received. Finish your current action to review and import it.",
                                false,
                                NativePdfInbox::dismiss,
                            )
                        if (model.isGuest && !portfolioHome && !guestImportActive)
                            GuestWorkspaceStatus(model, ::openGuestSettings)
                        if (model.isGuest) {
                            model.guestStorageError?.let { Notice(it, true, model::dismissGuestStorageError) }
                            model.guestImport?.failure?.let { Notice(it, true) { model.guestImport.clear() } }
                            model.guestImport?.duplicate?.let {
                                Notice("This PDF and its investment are already saved.", false) {
                                    model.guestImport.clear()
                                }
                            }
                            if (model.busy && !guestImportActive) {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                                model.guestImport?.progress?.let { stage ->
                                    Row {
                                        AppText(stage, Modifier.weight(1f))
                                        TextButton(onClick = model::cancelGuestImport) { AppText("Cancel") }
                                    }
                                }
                            }
                        }
                        when {
                            model.applicationBidForm != null ->
                                CompositionLocalProvider(LocalNumbersHidden provides model.numbersRevealBlocked) {
                                    ApplicationBidScreen(model, model.applicationBidForm!!) {
                                        tab = AppDestination.PORTFOLIO
                                        pendingEntry = false
                                        pendingIssueId = null
                                        documentDetail = null
                                        detail = null
                                        shareDetail = null
                                        investmentHistory = false
                                        couponList = false
                                    }
                                }
                            model.cashLedgerRequested -> CashLedgerScreen(model)
                            model.backupRequested -> EncryptedBackupScreen(model)
                            model.documentPreview != null && (model.user != null || model.isGuest) && !model.locked ->
                                PdfViewerScreen(model, model.documentPreview!!)
                            legalRoute != null ->
                                LegalScreen(legalRoute!!) { next ->
                                    legalHistory = legalHistory + legalRoute!!
                                    legalRoute = next
                                }
                            guestImportActive -> {
                                GuestImportContent(model, engine)
                            }
                            model.locked ->
                                UnlockScreen(model, continueAsGuest = { showGuestChoice = true }) { legalRoute = "hub" }
                            model.user == null && !model.isGuest ->
                                SignInScreen(
                                    model,
                                    continueAsGuest = { showGuestChoice = true },
                                    openIssueReport = { issueReportSource = "Sign in" },
                                ) {
                                    legalRoute = "hub"
                                }
                            model.guestMigration != null -> GuestMigrationScreen(model, model.guestMigration!!)
                            notificationPanel == NotificationPanel.SECURITY ->
                                SignInActivityScreen(model, securityNotificationId)
                            tab == AppDestination.NOTIFICATIONS && !childScreen ->
                                NotificationsScreen(
                                    model,
                                    openPortfolio = { tab = AppDestination.PORTFOLIO },
                                    openNotification = ::openNotification,
                                )
                            missingDocuments -> MissingDocumentsScreen(model, ::uploadMissing)
                            pendingEntry ->
                                CompositionLocalProvider(LocalNumbersHidden provides model.numbersRevealBlocked) {
                                    PendingBondScreen(model, pendingIssueId) {
                                        pendingEntry = false
                                        pendingIssueId = null
                                        tab = AppDestination.PORTFOLIO
                                    }
                                }
                            tab == AppDestination.SETTINGS && !childScreen ->
                                SettingsScreen(
                                    model,
                                    theme.wireValue,
                                    changeTheme = { value ->
                                        UiThemeMode.fromWireOrNull(value)?.let { option ->
                                            theme = option
                                            preferences.writeTheme(option.wireValue)
                                        }
                                    },
                                    chartStyle = chartStyle.wireValue,
                                    changeChartStyle = { value ->
                                        PortfolioChartStyle.fromWireOrNull(value)?.let { option ->
                                            chartStyle = option
                                            preferences.writeChartStyle(option.wireValue)
                                        }
                                    },
                                    openSimulator = { simulator = true },
                                    openEducation = { education = true },
                                    openBond = { detail = it },
                                    openLegal = { legalRoute = "hub" },
                                    openAbout = { legalRoute = "about" },
                                    openIntroduction = {
                                        brandIntroRequested = true
                                        replayIntroduction = true
                                        introductionRequested = true
                                    },
                                    openInvestmentTools = { investmentTools = true },
                                    openSignInActivity = {
                                        securityNotificationId = null
                                        notificationPanel = NotificationPanel.SECURITY
                                    },
                                    openGuest = { showGuestChoice = true },
                                    openIssueReport = { issueReportSource = "Settings" },
                                    page = settingsPage,
                                    openPage = { settingsPage = it },
                                    search = settingsSearch,
                                    recapToday = recapToday,
                                    presentedRecapYear = presentedRecapYear,
                                    openRecap = { year -> openArchivedRecap(year) },
                                    openLaunchRecap =
                                        if (launchRecapRequested) {
                                            { recap ->
                                                launchRecapRequested = false
                                                launchRecap = recap
                                                if (recap != null) {
                                                    presentedRecapYear =
                                                        maxOf(recap.year, presentedRecapYear ?: Int.MIN_VALUE)
                                                }
                                            }
                                        } else null,
                                )
                            editor != null -> PurchaseEditor(model, editor!!, { editor = null })
                            shareOrderEditor != null ->
                                ShareOrderScreen(
                                    model,
                                    shareOrderEditor!!,
                                    { shareOrderEditor = null },
                                    recordExecution = {
                                        equityEditor = it
                                        shareOrderEditor = null
                                    },
                                    uploadContract = ::uploadShareOrderContract,
                                )
                            equityEditor != null ->
                                EquityEditor(
                                    model,
                                    equityEditor!!,
                                    {
                                        equityEditor = null
                                        shareOrderEditor = null
                                    },
                                    pendingOrder =
                                        if (model.user != null)
                                            ({
                                                shareOrderEditor = JsonRecord()
                                                equityEditor = null
                                            })
                                        else null,
                                )
                            investmentTools ->
                                InvestmentToolsScreen(
                                    model,
                                    openCalendar = { date ->
                                        investmentTools = false
                                        openCalendarAt(date)
                                    },
                                    openHistory = {
                                        investmentTools = false
                                        investmentHistory = true
                                    },
                                )
                            simulator -> SimulatorScreen(model, engine) { simulator = false }
                            education -> EducationScreen(model) { education = false }
                            detail != null -> {
                                val purchase =
                                    model.purchases.firstOrNull { it.text("id") == detail!!.text("id") } ?: detail!!
                                BondDetailsScreen(
                                    model,
                                    purchase,
                                    engine,
                                    {
                                        confirmationTarget = purchase
                                        imported(it)
                                    },
                                    { detail = null },
                                    {
                                        editor = purchase
                                        detail = null
                                    },
                                )
                            }
                            sharePurchaseDetail != null ->
                                SharePurchaseDetailsScreen(
                                    model,
                                    sharePurchaseDetail!!,
                                    edit = { equityEditor = it },
                                    back = { sharePurchaseDetail = null },
                                )
                            shareDetail != null ->
                                shareUi.SaveableStateProvider(
                                    "shares:${model.origin}|${model.user?.text("id")}|${model.guestPath}|${model.guestViewRevision}|${shareDetail!!.text("ticker")}|${shareDetail!!.text("currency")}",
                                ) {
                                    ShareDetailsScreen(
                                        model,
                                        shareDetail!!,
                                        managePending =
                                            if (model.user != null && !model.isGuest) ({ shareOrderEditor = it })
                                            else null,
                                        uploadPendingContract =
                                            if (model.user != null && !model.isGuest) ::uploadShareOrderContract
                                            else null,
                                        openPurchase = { sharePurchaseDetail = it },
                                    )
                                }
                            documentDetail != null ->
                                DocumentDetailsScreen(
                                    model,
                                    documentDetail!!,
                                    openBond = { detail = it },
                                    openShare = { shareDetail = it },
                                )
                            couponList ->
                                calendarUi.SaveableStateProvider(couponsStateKey) {
                                    YearlyCouponsScreen(model, openBond = { detail = it })
                                }
                            investmentHistory ->
                                InvestmentHistoryScreen(model, openShare = { shareDetail = it }) { detail = it }
                            tab == AppDestination.PORTFOLIO ->
                                PortfolioScreen(
                                    model,
                                    openNotifications = {
                                        if (model.isGuest) openGuestSettings() else openNotificationInbox()
                                    },
                                    unreadNotifications = model.unreadNotifications,
                                    openShare = { shareDetail = it },
                                    uploadPending = ::uploadPendingPurchase,
                                    openMissing = ::uploadMissing,
                                    allMissing = { missingDocuments = true },
                                    seeAll = { investmentHistory = true },
                                    openCalendar = ::openCalendarAt,
                                    detail = { detail = it },
                                    addBond = { editor = JsonRecord() },
                                    addShare = { equityEditor = JsonRecord() },
                                    editShareOrder = { shareOrderEditor = it },
                                    addTemporaryBond = {
                                        pendingIssueId = null
                                        pendingEntry = true
                                    },
                                )
                            tab == AppDestination.CALENDAR ->
                                calendarUi.SaveableStateProvider(calendarStateKey) {
                                    CalendarScreen(
                                        model,
                                        initialDate = calendarFocus?.let(::calendarDate),
                                        addTemporaryPurchase = { issue ->
                                            pendingIssueId = issue.text("id")
                                            pendingEntry = true
                                        },
                                    )
                                }
                            tab == AppDestination.DOCUMENTS && model.isGuest ->
                                DocumentsScreen(
                                    model,
                                    openBond = { detail = it },
                                    openShare = { shareDetail = it },
                                    openDetails = { documentDetail = it },
                                )
                            tab == AppDestination.DOCUMENTS ->
                                documentUi.SaveableStateProvider(
                                    "documents:${model.origin}|${model.user?.text("id")}|${model.guestPath}|${model.guestViewRevision}",
                                ) {
                                    DocumentsHub(
                                        model,
                                        engine,
                                        importReview,
                                        confirmationTarget,
                                        section = documentSection.wireValue,
                                        changeSection = { value ->
                                            DocumentSection.fromWireOrNull(value)?.let { documentSection = it }
                                        },
                                        showHint = showImportHint,
                                        dismissHint = {
                                            showImportHint = false
                                            preferences.writeImportHintDismissed(true)
                                        },
                                        beginImport = ::beginDocumentImport,
                                        reviewed = ::imported,
                                        done = {
                                            importReview = null
                                            confirmationTarget = null
                                            detail = null
                                        },
                                        openPurchase = ::openImportedPurchase,
                                        openMissing = { missingDocuments = true },
                                        openBond = { detail = it },
                                        openShare = { shareDetail = it },
                                        openDetails = { documentDetail = it },
                                        recap = chatRecap,
                                        recapYearToDate = previewNoticeYear == recapToday.year,
                                        recapOpenRequested = chatRecapOpenRequested,
                                        recapRequestHandled = {
                                            chatRecapOpenRequested = false
                                            model.currentRecapPreviewNotification?.let {
                                                model.readNotification(it.text("id"))
                                            }
                                        },
                                        recapPlayer = { recap, yearToDate, autoPlay, close ->
                                            InvestmentYearRecapScreen(
                                                recap,
                                                onClose = close,
                                                yearToDate = yearToDate,
                                                embedded = true,
                                                autoPlay = autoPlay,
                                            )
                                        },
                                    )
                                }
                            tab == AppDestination.STOCKS -> StocksScreen(model, openShare = { shareDetail = it })
                        }
                    }
                }
                if (model.user != null && !model.locked && notificationPanel == NotificationPanel.TARGET) {
                    InvestmentTargetDialog(model) { notificationPanel = null }
                }
                if (!model.locked)
                    issueReportSource?.let { source ->
                        IssueReportScreen(source, close = { issueReportSource = null })
                    }
            }
            if (privacyHintVisible && model.numbersHidden && !model.locked)
                AlertDialog(
                    onDismissRequest = { privacyHintVisible = false },
                    icon = { AppIcon(Icons.Outlined.VisibilityOff, null) },
                    title = { AppText("Numbers are hidden") },
                    text = { AppText(privacyHintText) },
                    confirmButton = { TextButton(onClick = { privacyHintVisible = false }) { AppText("Got it") } },
                )
        }
    }
}
