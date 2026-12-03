package dev.orestegabo.portfolio.investments

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

// Page sections render existing settings; drafts and navigation stay with SettingsScreen.
@Composable
internal fun SettingsNotificationSection(onPreferences: () -> Unit) {
    SettingsSection("Notifications") {
        SettingsRow(
            Icons.Outlined.Notifications,
            "Notification preferences",
            "Categories & coupon receipts",
            onClick = onPreferences,
        )
        if (NativePushBridge.available) {
            SettingsDivider()
            SettingsRow(
                Icons.Outlined.PhoneIphone,
                "Phone notifications",
                if (NativePushBridge.allowed) "Enabled" else "Disabled",
                onClick = NativePushBridge::requestPermission,
            )
        }
    }
}

@Composable
internal fun SettingsWidgetSection(onSmallWidget: () -> Unit, onMediumWidget: () -> Unit) {
    SettingsSection("Home screen widgets") {
        SettingsRow(
            Icons.Outlined.CalendarMonth,
            "What’s next · Small",
            "One upcoming event · no amounts",
            onClick = onSmallWidget,
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.CalendarMonth,
            "What’s next · Medium",
            "Two upcoming events · no amounts",
            onClick = onMediumWidget,
        )
    }
}

@Composable
internal fun SettingsPrivacySection(model: PortfolioModel, onPrivacy: () -> Unit, onDeleteAccount: () -> Unit) {
    SettingsSection("Privacy") {
        SettingsRow(
            Icons.Outlined.ScreenLockPortrait,
            "Protect screenshots & recordings",
            captureProtectionDescription,
            toggleState = model.captureProtectionEnabled,
            onClick = { model.updateScreenCapturePermission(model.captureProtectionEnabled) },
            trailing = {
                Switch(
                    checked = model.captureProtectionEnabled,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            },
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.VisibilityOff,
            "Hide numbers",
            if (model.numbersRevealBlocked) "Temporarily required by capture protection"
            else "Conceal financial figures throughout the app",
            enabled = !model.numbersRevealBlocked,
            toggleState = model.numbersConcealed,
            onClick = model::toggleNumberVisibility,
            trailing = {
                Switch(
                    checked = model.numbersConcealed,
                    enabled = !model.numbersRevealBlocked,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            },
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.Vibration,
            "Shake to hide numbers",
            "Shake again to show them",
            toggleState = model.shakeToHideEnabled,
            onClick = { model.updateShakeToHide(!model.shakeToHideEnabled) },
            trailing = {
                Switch(
                    checked = model.shakeToHideEnabled,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            },
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.PrivacyTip,
            "PDF imports & your data",
            "How your documents are handled",
            onClick = onPrivacy,
        )
        if (model.canDeleteAccount) {
            SettingsDivider()
            SettingsRow(
                Icons.Outlined.DeleteForever,
                "Delete account",
                "Permanently remove your account and data",
                enabled = !model.busy,
                tint = MaterialTheme.colorScheme.error,
                onClick = onDeleteAccount,
            )
        }
    }
}

@Composable
internal fun SettingsAppearanceSection(
    theme: String,
    changeTheme: (String) -> Unit,
    chartStyle: String,
    onChartStyle: () -> Unit,
) {
    SettingsSection("Appearance") {
        LanguageOptions()
        SettingsDivider()
        AppearanceOptions(theme, changeTheme)
        SettingsDivider()
        SettingsRow(
            Icons.AutoMirrored.Outlined.ShowChart,
            "Chart style",
            chartStyle.replaceFirstChar { it.uppercase() },
            onClick = onChartStyle,
        )
    }
}

@Composable
internal fun SettingsInvestingSection(
    model: PortfolioModel,
    targetExpanded: Boolean,
    onToggleGoal: () -> Unit,
    onEditGoal: () -> Unit,
) {
    SettingsSection("Investing") {
        SettingsRow(
            Icons.Outlined.AccountBalanceWallet,
            "Cash & transactions",
            "Sales, dividends, deposits and withdrawals",
            onClick = { model.openCashLedger() },
        )
        SettingsDivider()
        if (model.isGuest && !model.sampleGuest) {
            SettingsRow(
                Icons.Outlined.Lock,
                "Encrypted backup",
                "Back up or restore your private guest workspace",
                onClick = { model.backupRequested = true },
            )
            SettingsDivider()
        }
        Column(if (LocalReducedMotion.current) Modifier else Modifier.animateContentSize()) {
            SettingsRow(
                Icons.Outlined.Flag,
                "Investment goal",
                privateFinancialValue(
                    "${localized(if (model.investmentGoal.period == InvestmentGoalPeriod.YEARLY) "Yearly" else "Monthly")} · ${money(model.investmentGoal.amount.toDouble(), "RWF")}",
                ),
                onClick = onToggleGoal,
                modifier =
                    Modifier.semantics {
                        stateDescription = localized(if (targetExpanded) "Expanded" else "Collapsed")
                    },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = model.canEditInvestments,
                            onClick = onEditGoal,
                        ) {
                            AppIcon(
                                Icons.Outlined.Edit,
                                "Edit investment goal",
                                Modifier.size(20.dp),
                            )
                        }
                        AppIcon(
                            if (targetExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            null,
                            Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
            if (targetExpanded) {
                SettingsDivider()
                InvestmentGoalBreakdown(model)
            }
        }
    }
}

@Composable
internal fun SettingsSecuritySection(
    model: PortfolioModel,
    openSignInActivity: () -> Unit,
    onEnableSecure: () -> Unit,
    onPasswords: () -> Unit,
) {
    SettingsSection("Security") {
        SettingsRow(
            Icons.Outlined.Devices,
            "Sign-in activity",
            "Review recorded devices",
            onClick = openSignInActivity,
        )
        SettingsDivider()
        SettingsRow(
            when (model.unlockLabel) {
                "Face ID" -> Icons.Outlined.Face
                "Touch ID" -> Icons.Outlined.Fingerprint
                else -> Icons.Outlined.Lock
            },
            "Secure sign-in",
            if (model.secureSignInEnabled) "Unlock with ${localized(model.unlockLabel)}"
            else if (model.secureSignInAvailable) "Remember sign-in on this device"
            else "Set up a device screen lock first",
            enabled = !model.busy && (model.secureSignInAvailable || model.secureSignInEnabled),
            toggleState = model.secureSignInEnabled,
            onClick = {
                if (model.secureSignInEnabled) model.disableSecureSignIn() else onEnableSecure()
            },
            trailing = {
                Switch(
                    checked = model.secureSignInEnabled,
                    onCheckedChange = null,
                    enabled = !model.busy && (model.secureSignInAvailable || model.secureSignInEnabled),
                    modifier = Modifier.clearAndSetSemantics {},
                )
            },
        )
        if (model.secureSignInEnabled) {
            SettingsDivider()
            SettingsRow(
                Icons.Outlined.LockClock,
                "Lock app now",
                "Require device authentication to reopen",
                enabled = !model.busy,
                onClick = model::lock,
            )
        }
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.Password,
            "Passwords & AutoFill",
            "Use your phone’s password manager",
            onClick = onPasswords,
        )
    }
}

@Composable
internal fun SettingsToolsSection(
    busy: Boolean,
    openInvestmentTools: () -> Unit,
    openSimulator: () -> Unit,
    openEducation: () -> Unit,
    onReport: () -> Unit,
    onFindPurchases: () -> Unit,
) {
    SettingsSection("Tools") {
        SettingsRow(
            Icons.Outlined.PictureAsPdf,
            "Portfolio report",
            "All years · PDF export",
            enabled = !busy,
            onClick = onReport,
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.Payments,
            "Investment outlook",
            "Scheduled cash flows & recorded buying fees",
            onClick = openInvestmentTools,
        )
        SettingsDivider()
        SettingsRow(Icons.Outlined.Calculate, "Investment simulator", onClick = openSimulator)
        SettingsDivider()
        SettingsRow(
            Icons.AutoMirrored.Outlined.MenuBook,
            "Bond education",
            onClick = openEducation,
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.Search,
            "Find bond purchases",
            onClick = onFindPurchases,
        )
    }
}

@Composable
internal fun SettingsAboutSection(openAbout: () -> Unit, openIntroduction: () -> Unit) {
    SettingsSection("About") {
        SettingsRow(
            Icons.Outlined.Info,
            "About Inzira",
            "The app, the brand and how to reach us",
            onClick = openAbout,
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.AutoStories,
            "Replay introduction",
            "A quick tour of Inzira",
            onClick = openIntroduction,
        )
    }
}

@Composable
internal fun SettingsSupportSection(openIssueReport: () -> Unit, onContactSupport: () -> Unit) {
    SettingsSection("Help & support") {
        SettingsRow(
            Icons.Outlined.BugReport,
            "Report a problem",
            "Bugs, incorrect data or anything that is not working",
            onClick = openIssueReport,
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.Email,
            "Contact support",
            BrandContacts.SUPPORT,
            onClick = onContactSupport,
        )
    }
}

@Composable
internal fun SettingsLegalSection(openLegal: () -> Unit) {
    SettingsSection("Legal & privacy") {
        SettingsRow(
            Icons.Outlined.Policy,
            "Legal documents",
            "Terms, privacy, data rights & credits",
            onClick = openLegal,
        )
    }
}

@Composable
internal fun SettingsLinksSection(isGuest: Boolean, origin: String, onOpenUrl: (String) -> Unit) {
    SettingsSection("Links", "These links open in your browser.") {
        val links =
            listOf(
                Triple(OFFICIAL_WEBSITE_ORIGIN, "Inzira", Icons.Outlined.Language),
                *if (!isGuest)
                    arrayOf(
                        Triple(
                            origin + "/portfolio",
                            "Portfolio website",
                            Icons.Outlined.AccountBalanceWallet,
                        ),
                    )
                else emptyArray(),
                *if (!isGuest)
                    arrayOf(
                        Triple(
                            origin + "/create-password",
                            "Password setup",
                            Icons.Outlined.Key,
                        ),
                    )
                else emptyArray(),
            )
        links.forEachIndexed { index, (url, title, icon) ->
            if (index > 0) SettingsDivider()
            SettingsRow(
                icon,
                title,
                onClick = { onOpenUrl(url) },
                trailing = {
                    AppIcon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        "Opens in browser",
                        Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }
    }
}

@Composable
internal fun SettingsAdministrationSection(busy: Boolean, onAccounts: () -> Unit, onInvitations: () -> Unit) {
    SettingsSection("Administration") {
        SettingsRow(
            Icons.Outlined.ManageAccounts,
            "Accounts",
            "View registered accounts",
            enabled = !busy,
            onClick = onAccounts,
        )
        SettingsDivider()
        SettingsRow(
            Icons.Outlined.PersonAdd,
            "Invitations",
            "Create and manage invitations",
            enabled = !busy,
            onClick = onInvitations,
        )
    }
}

@Composable
internal fun SettingsGuestDataSection(busy: Boolean, onTransfer: () -> Unit) {
    SettingsSection("Guest data") {
        SettingsRow(
            Icons.Outlined.PhoneIphone,
            "Transfer Guest Data",
            "Review data saved on this device",
            enabled = !busy,
            onClick = onTransfer,
        )
    }
}

@Composable
internal fun SettingsSessionSection(busy: Boolean, openGuest: () -> Unit, onSignOut: () -> Unit) {
    SettingsSection("Session") {
        SettingsRow(
            Icons.Outlined.PersonOutline,
            "Continue as Guest",
            onClick = openGuest,
            trailing = {},
        )
        SettingsRow(
            Icons.AutoMirrored.Filled.Logout,
            "Sign out",
            enabled = !busy,
            tint = MaterialTheme.colorScheme.error,
            onClick = onSignOut,
            trailing = {},
        )
    }
}
