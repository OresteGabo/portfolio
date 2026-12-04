package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AreaChart
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

// Modal presentation is stateless; SettingsScreen owns draft lifetime and action/reset ordering.
@Composable
internal fun SettingsPublisherDialog(
    email: String,
    enabled: Boolean,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            AppText(if (enabled) "Allow shared-data publication?" else "Remove publication permission?")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppText(email)
                AppText(
                    "This permission allows publishing reference data that affects all users. It does not grant owner administration access.",
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = onConfirm,
            ) {
                AppText(if (enabled) "Allow publication" else "Remove permission")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { AppText("Cancel") } },
    )
}

@Composable
internal fun SettingsInformationDialog(title: String, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { AppText(title) },
        text = {
            AppText(
                message,
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { AppText("Done") } },
    )
}

@Composable
internal fun SettingsSecureSignInDialog(
    unlockLabel: String,
    busy: Boolean,
    password: String,
    onPasswordChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { AppText("Enable secure sign-in") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppText(
                    "Confirm your password to unlock with ${localized(unlockLabel)}. The app locks when you leave it and remembers your sign-in after a restart.",
                )
                OutlinedTextField(
                    password,
                    onPasswordChange,
                    Modifier.fillMaxWidth().semantics { contentType = ContentType.Password },
                    singleLine = true,
                    label = { AppText("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            platformImeOptions = credentialImeOptions(CredentialInput.PASSWORD),
                        ),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.isNotBlank() && !busy,
                onClick = onConfirm,
            ) {
                AppText("Enable")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
            ) {
                AppText("Cancel")
            }
        },
    )
}

@Composable
internal fun SettingsChartStyleDialog(chartStyle: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { AppText("Chart style") },
        text = {
            Column {
                listOf(
                        PortfolioChartStyle.AREA to Icons.Outlined.AreaChart,
                        PortfolioChartStyle.LINE to Icons.AutoMirrored.Outlined.ShowChart,
                        PortfolioChartStyle.BARS to Icons.Outlined.BarChart,
                    )
                    .forEach { (value, icon) ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(
                                    selected = PortfolioChartStyle.fromWireOrNull(chartStyle) == value,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelect(value.wireValue)
                                    },
                                )
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AppIcon(icon, null)
                            AppText(value.wireValue.replaceFirstChar { it.uppercase() }, Modifier.weight(1f))
                            RadioButton(
                                selected = PortfolioChartStyle.fromWireOrNull(chartStyle) == value,
                                onClick = null,
                            )
                        }
                    }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { AppText("Cancel") } },
    )
}

@Composable
internal fun SettingsDeleteAccountDialog(
    email: String,
    busy: Boolean,
    password: String,
    onPasswordChange: (String) -> Unit,
    onExportReport: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { AppText("Delete account?") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppText(
                    "Permanently delete $email, its investments, documents and active sessions. This cannot be undone. Files you downloaded and entries in your phone’s password manager remain on your device.",
                )
                AppText(
                    "Save a report before deleting. It includes financial figures; download original PDFs separately from Documents.",
                )
                OutlinedButton(
                    enabled = !busy,
                    onClick = onExportReport,
                ) {
                    AppIcon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    AppText("Save portfolio report")
                }
                OutlinedTextField(
                    password,
                    onPasswordChange,
                    Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { AppText("Confirm your password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            platformImeOptions = credentialImeOptions(CredentialInput.PASSWORD),
                        ),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.isNotBlank() && !busy,
                onClick = onConfirm,
            ) {
                AppText("Delete account", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
            ) {
                AppText("Cancel")
            }
        },
    )
}

@Composable
internal fun SettingsLogoutDialog(busy: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { AppText("Sign out?") },
        text = {
            AppText(
                "Saved secure sign-in will be removed from this device. Your portfolio and password-manager entries remain available.",
            )
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = onConfirm,
            ) {
                AppText("Sign out", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { AppText("Cancel") } },
    )
}
