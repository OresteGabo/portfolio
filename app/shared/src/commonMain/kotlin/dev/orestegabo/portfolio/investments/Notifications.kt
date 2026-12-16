package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Native delivery only; accounts, unread state and all financial calculations live in Spring. */
object NativePushBridge {
    var liveStartToken by mutableStateOf("")
        private set

    var liveActivities by mutableStateOf<List<JsonRecord>>(emptyList())
        private set

    fun liveStartTokenChanged(token: String) {
        liveStartToken = token
    }

    fun liveActivityTokenChanged(activityId: String, calendarId: String, month: String, token: String) {
        liveActivities =
            liveActivities.filter { it.text("activityId") != activityId } +
                JsonRecord()
                    .put("activityId", activityId)
                    .put("calendarId", calendarId)
                    .put("month", month)
                    .put("token", token)
    }

    private var reminderCleanup: ((String) -> Unit)? = null

    fun installReminderCleanup(cleanup: (String) -> Unit) {
        reminderCleanup = cleanup
    }

    fun reconcileReminders(months: String) {
        val selected = months.split(',').toSet()
        liveActivities = liveActivities.filter { it.text("month") in selected }
        reminderCleanup?.invoke(months)
    }

    var deviceId: String = ""
        private set

    var platform: String = ""
        private set

    fun identify(deviceId: String, platform: String) {
        this.deviceId = deviceId
        this.platform = platform
    }

    internal var deviceModel: String = ""
    internal var osVersion: String = ""
    internal var appVersion: String = ""
    var registration by mutableStateOf<JsonRecord?>(null)
        private set

    var available by mutableStateOf(false)
        private set

    var allowed by mutableStateOf(false)
        private set

    var inboxRequest by mutableIntStateOf(0)
        private set

    var updateRevision by mutableIntStateOf(0)
        private set

    fun priceUpdate() {
        updateRevision++
    }

    private var accountRefresh: (() -> Unit)? = null

    fun installAccountRefresh(refresh: () -> Unit) {
        accountRefresh = refresh
    }

    fun accountReady() {
        accountRefresh?.invoke()
    }

    private var permissionAction: (() -> Unit)? = null

    fun install(available: Boolean, allowed: Boolean, requestPermission: () -> Unit) {
        this.available = available
        this.allowed = allowed
        permissionAction = requestPermission
    }

    fun permissionChanged(allowed: Boolean) {
        this.allowed = allowed
    }

    fun register(deviceId: String, platform: String, token: String, environment: String) {
        registration =
            JsonRecord()
                .put("deviceId", deviceId)
                .put("platform", platform)
                .put("token", token)
                .put("environment", environment)
    }

    fun openInbox() {
        inboxRequest++
    }

    fun requestPermission() {
        permissionAction?.invoke()
    }
}

@Composable
fun NotificationBell(
    unread: Int,
    open: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = LocalContentColor.current,
) {
    IconButton(onClick = open) {
        BadgedBox(badge = { if (unread > 0) Badge { AppText(if (unread > 99) "99+" else unread.toString()) } }) {
            AppIcon(Icons.Outlined.Notifications, "Notifications", tint = tint)
        }
    }
}

@Composable
fun NotificationsScreen(model: PortfolioModel, openPortfolio: () -> Unit, openNotification: (JsonRecord) -> Unit) {
    val groups = notificationDateGroups(model.notifications, model.notificationDate)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (model.notifications.isNotEmpty())
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AppText("Latest", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (model.unreadNotifications > 0 || model.markingAllNotificationsRead) {
                        TextButton(
                            onClick = model::markAllNotificationsAsRead,
                            enabled = !model.notificationsLoading && !model.markingAllNotificationsRead,
                        ) {
                            AppText(if (model.markingAllNotificationsRead) "Marking as read…" else "Mark all as read")
                        }
                    }
                    IconButton(
                        onClick = { model.refreshNotifications() },
                        enabled = !model.notificationsLoading && !model.markingAllNotificationsRead,
                    ) {
                        AppIcon(Icons.Outlined.Refresh, "Refresh")
                    }
                }
            }
        if (model.notificationsLoading || model.markingAllNotificationsRead)
            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (model.notifications.isNotEmpty() && NativePushBridge.available && !NativePushBridge.allowed)
            item {
                OutlinedButton(onClick = NativePushBridge::requestPermission, modifier = Modifier.fillMaxWidth()) {
                    AppText("Enable phone notifications")
                }
            }
        model.notificationsError?.let { message ->
            item {
                if (model.notifications.isEmpty())
                    EmptyState(
                        title = "Notifications unavailable",
                        icon = Icons.Outlined.CloudOff,
                        description = message,
                        action = EmptyStateAction("Retry", { model.refreshNotifications() }, Icons.Outlined.Refresh),
                        secondaryAction = EmptyStateAction("Go to Home", openPortfolio),
                    )
                else {
                    AppText(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { model.refreshNotifications() }) { AppText("Retry") }
                }
            }
        }
        if (model.notifications.isEmpty() && !model.notificationsLoading && model.notificationsError == null)
            item {
                val enablePush = NativePushBridge.available && !NativePushBridge.allowed
                EmptyState(
                    title = "You’re all caught up",
                    icon = Icons.Outlined.Notifications,
                    description = "Updates will appear here.",
                    badgeIcon = Icons.Outlined.Done,
                    action =
                        if (enablePush)
                            EmptyStateAction(
                                "Enable phone notifications",
                                NativePushBridge::requestPermission,
                                Icons.Outlined.Notifications,
                            )
                        else EmptyStateAction("Go to Home", openPortfolio, Icons.Outlined.Home),
                    secondaryAction = if (enablePush) EmptyStateAction("Go to Home", openPortfolio) else null,
                )
            }
        groups.forEach { (group, notifications) ->
            item(key = "notification-date/${group.name}") {
                AppText(
                    group.title,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(notifications, key = { it.text("id") }) { item ->
                if (
                    item.text("kind").isNotBlank() &&
                        NotificationKind.fromWireOrNull(item.text("kind")) != NotificationKind.PRICES
                ) {
                    GeneralNotificationCard(model, item, openNotification)
                } else PriceNotificationCard(item) { model.readNotification(item.text("id")) }
            }
        }
        if (model.notificationNextBefore != null)
            item {
                TextButton(
                    onClick = { model.moreNotifications() },
                    enabled = !model.notificationsLoading && !model.markingAllNotificationsRead,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppText("Earlier notifications")
                }
            }
    }
}

internal fun JsonRecord.withDeviceIdentity(): JsonRecord = apply {
    if (NativePushBridge.deviceId.isNotBlank())
        put("deviceId", NativePushBridge.deviceId)
            .put("platform", NativePushBridge.platform)
            .put("deviceModel", NativePushBridge.deviceModel)
            .put("osVersion", NativePushBridge.osVersion)
            .put("appVersion", NativePushBridge.appVersion)
}

@Composable
private fun GeneralNotificationCard(model: PortfolioModel, item: JsonRecord, open: (JsonRecord) -> Unit) {
    val kind = NotificationKind.fromWireOrNull(item.text("kind"))
    val destination = notificationDestination(item)
    val recapYear = recapNotificationYear(item)
    val recapPreviewYear = recapPreviewNotificationYear(item)
    val received =
        if (kind == NotificationKind.COUPONS)
            model.couponReceipt(item.text("purchaseId"), item.text("dueDate"))?.optBoolean("received")
                ?: item.optBoolean("received")
        else false
    val automatic =
        (model.couponReceipt(item.text("purchaseId"), item.text("dueDate"))?.text("method")
            ?: item.text("receiptMethod")) == "automatic"
    val title =
        when (kind) {
            NotificationKind.COUPONS ->
                if (received && automatic) "Coupon marked automatically"
                else if (received) "Coupon received"
                else if (item.text("stage") == "soon") "Upcoming coupon" else "Coupon due"
            NotificationKind.MATURITIES -> "Bond maturity"
            NotificationKind.SUBSCRIPTIONS ->
                when (SubscriptionStage.fromWireOrNull(item.text("stage"))) {
                    SubscriptionStage.FORM -> "Application form available"
                    SubscriptionStage.CLOSING -> "Subscriptions closing"
                    SubscriptionStage.CLOSED -> "Subscriptions closed"
                    else -> "Subscriptions open"
                }
            NotificationKind.PENDING ->
                if (item.text("stage") == "issuance") "Bond terms are now available"
                else "Purchase awaiting confirmation"
            NotificationKind.DOCUMENTS ->
                if (item.text("stage") == "issuance") "Issuance results linked" else "Missing purchase document"
            NotificationKind.TARGETS ->
                if (item.text("goalPeriod") == "yearly") "Yearly goal reached" else "Monthly target reached"
            NotificationKind.REPORTS -> "Portfolio report saved."
            NotificationKind.SECURITY -> "New device signed in"
            else ->
                when {
                    recapYear != null -> "Your $recapYear recap is ready"
                    recapPreviewYear != null -> "Your $recapPreviewYear recap preview is ready"
                    else -> "Notifications"
                }
        }
    val icon =
        when (kind) {
            NotificationKind.COUPONS -> Icons.Outlined.Payments
            NotificationKind.MATURITIES -> Icons.Outlined.AccountBalance
            NotificationKind.SUBSCRIPTIONS -> Icons.Outlined.CalendarMonth
            NotificationKind.PENDING -> Icons.Outlined.HourglassEmpty
            NotificationKind.DOCUMENTS,
            NotificationKind.REPORTS -> Icons.Outlined.Description
            NotificationKind.TARGETS -> Icons.Outlined.Flag
            NotificationKind.SECURITY -> Icons.Outlined.Security
            else ->
                if (recapYear != null || recapPreviewYear != null) Icons.Outlined.PlayArrow
                else Icons.Outlined.Notifications
        }
    Card(
        onClick = {
            model.readNotification(item.text("id"))
            if (destination == NotificationDestination.RECAP || destination == NotificationDestination.RECAP_PREVIEW)
                open(item)
        },
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (item.optBoolean("read")) MaterialTheme.colorScheme.surfaceContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 1.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(icon, null, Modifier.size(26.dp))
                Column(Modifier.weight(1f)) {
                    AppText(title, fontWeight = FontWeight.SemiBold)
                    AppText(item.text("date"), style = MaterialTheme.typography.labelSmall)
                }
            }
            if (item.text("stage") == "issuance")
                AppText(
                    "Public bond terms and the issuance PDF are available. Your personal allocation has not been confirmed by this report.",
                    style = MaterialTheme.typography.bodySmall,
                )
            if (item.text("title").isNotBlank())
                AppText(displayRecordValue(item.text("title")), style = MaterialTheme.typography.bodyMedium)
            if (item.text("dueDate").isNotBlank())
                AppText(item.text("dueDate"), style = MaterialTheme.typography.bodyMedium)
            if (item.has("amount"))
                FinancialText(
                    money(item.optDouble("amount"), item.text("currency").ifBlank { "RWF" }),
                    style = MaterialTheme.typography.titleMedium,
                )
            if (kind == NotificationKind.TARGETS) {
                AppText(item.text("month"), style = MaterialTheme.typography.bodySmall)
                if (item.optDouble("pending", 0.0) > 0)
                    AppText("Includes pending investments.", style = MaterialTheme.typography.bodySmall)
            }
            if (kind == NotificationKind.SECURITY) {
                AppText(securityDeviceTitle(item), style = MaterialTheme.typography.bodyMedium)
                securityDeviceSoftware(item)
                    .takeIf { it.isNotBlank() }
                    ?.let { AppText(it, style = MaterialTheme.typography.bodySmall) }
                item
                    .text("signedInAt")
                    .takeIf { it.isNotBlank() }
                    ?.let { AppText(displayTimestamp(it), style = MaterialTheme.typography.bodySmall) }
            }
            if (item.optBoolean("resolved")) AppText("Resolved", style = MaterialTheme.typography.labelMedium)
            else if (kind == NotificationKind.COUPONS && item.text("dueDate") <= model.notificationDate.toString()) {
                if (received) {
                    AppText(
                        if (automatic) "Marked automatically" else "Confirmed by you",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    if (automatic) {
                        AppText(
                            "Automatic markings follow your settings; they do not verify payment into your account.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(
                            enabled = !model.busy,
                            onClick = { model.confirmCoupon(item.text("purchaseId"), item.text("dueDate"), true) },
                        ) {
                            AppText("Confirm received")
                        }
                    }
                    TextButton(
                        enabled = !model.busy,
                        onClick = { model.confirmCoupon(item.text("purchaseId"), item.text("dueDate"), false) },
                    ) {
                        AppText("Mark not received")
                    }
                } else
                    Button(
                        enabled = !model.busy,
                        onClick = { model.confirmCoupon(item.text("purchaseId"), item.text("dueDate")) },
                    ) {
                        AppText("Confirm received")
                    }
            } else
                destination?.let { destination ->
                    TextButton(
                        enabled = !model.busy,
                        onClick = {
                            model.readNotification(item.text("id"))
                            open(item)
                        },
                    ) {
                        AppText(destination.label)
                    }
                }
        }
    }
}
