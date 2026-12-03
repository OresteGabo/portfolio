package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun SignInActivityScreen(model: PortfolioModel, notificationId: String?) {
    var activity by remember(model.origin, model.user?.text("id"), notificationId) { mutableStateOf<JsonRecord?>(null) }
    var attempted by remember(notificationId) { mutableStateOf(false) }
    LaunchedEffect(attempted, model.busy, notificationId) {
        if (!attempted && !model.busy) {
            attempted = true
            model.action {
                activity = model.readSignInActivity(notificationId)
            }
        }
    }
    val devices = activity?.rows("devices").orEmpty()
    val highlight = activity?.text("highlightDeviceId").orEmpty()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            AppText(
                "These are devices recorded when signing in, not a list of active sessions. Reinstalling the app can register a device again.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        item { AppText("Times use your device’s time zone.", style = MaterialTheme.typography.bodySmall) }
        if (activity == null)
            item {
                if (!attempted || model.busy) LoadingState()
                else {
                    AppText("Sign-in activity could not be loaded. Try again.", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { attempted = false }) { AppText("Retry") }
                }
            }
        else {
            if (devices.isEmpty()) item { EmptyState("No recorded devices", icon = Icons.Outlined.Devices) }
            if (highlight.isNotBlank() && devices.none { it.text("deviceId") == highlight })
                item {
                    AppText(
                        "This alert’s device is no longer in the recent device list.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            items(devices, key = { it.text("deviceId") }) { device ->
                val selected = device.text("deviceId") == highlight
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color =
                        if (selected) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppIcon(
                            if (device.text("platform") == "ios") Icons.Outlined.PhoneIphone
                            else Icons.Outlined.PhoneAndroid,
                            null,
                        )
                        AppText(securityDeviceTitle(device), fontWeight = FontWeight.SemiBold)
                        securityDeviceSoftware(device)
                            .takeIf { it.isNotBlank() }
                            ?.let { AppText(it, style = MaterialTheme.typography.bodySmall) }
                        if (device.text("lastSeen").isNotBlank()) {
                            AppText("Last seen", style = MaterialTheme.typography.labelSmall)
                            AppText(
                                displayTimestamp(device.text("lastSeen")),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (selected) AppText("Device from this alert", style = MaterialTheme.typography.labelMedium)
                        if (device.text("deviceId") == NativePushBridge.deviceId)
                            AppText("This device", style = MaterialTheme.typography.labelMedium)
                        AppText("First recorded", style = MaterialTheme.typography.labelSmall)
                        AppText(displayTimestamp(device.text("firstSeen")), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item { TextButton(enabled = !model.busy, onClick = { attempted = false }) { AppText("Refresh") } }
        }
    }
}
