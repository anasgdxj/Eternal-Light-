package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.AppUpdateUiState
import com.example.data.update.UpdateCheckResult
import com.example.ui.components.DeveloperDuaSettingsSection
import com.example.ui.components.GroupedHairlineDivider
import com.example.ui.components.GroupedSectionHeader
import com.example.ui.components.GroupedSettingRow
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.GroupedSwitchRow
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SettingsBackupRows
import com.example.ui.components.SettingsMushafFontRows
import com.example.ui.components.SettingsUpdateRows
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import java.io.File

internal const val NOOR_WEBSITE_URL = "https://noor-alabad.pages.dev/"
internal const val NOOR_PRIVACY_URL = "https://noor-alabad.pages.dev/privacy"
internal const val NOOR_DOWNLOAD_URL = "https://noor-alabad.pages.dev/downloads/app-release.apk"
internal const val DEVELOPER_INSTAGRAM_URL = "https://www.instagram.com/anasgdxj/"
internal const val DEVELOPER_YOUTUBE_URL = "https://www.youtube.com/@anasgdxj"
internal const val DEVELOPER_TELEGRAM_URL = "https://t.me/Lightforever0"

@Composable
internal fun SettingsAboutSection(
    developerDuaBannerEnabled: Boolean,
    developerDuaAmeenCount: Int,
    onToggleDeveloperDuaBanner: (Boolean) -> Unit,
    onSayDeveloperDuaAmeen: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onShareApp: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSectionHeader(title = strings.sectionAbout)
        GroupedSettingsCard {
            GroupedSettingRow(
                title = strings.versionBuildTitle,
                valueText = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                icon = Icons.Rounded.Info
            )
            GroupedHairlineDivider()
            GroupedSettingRow(
                title = strings.privacyPolicyTitle,
                icon = Icons.Rounded.PrivacyTip,
                showChevron = true,
                onClick = { onOpenUrl(NOOR_PRIVACY_URL) },
                modifier = Modifier.testTag("settings_privacy_policy_button")
            )
            GroupedHairlineDivider()
            GroupedSettingRow(
                title = strings.officialWebsiteTitle,
                icon = Icons.Rounded.Language,
                showChevron = true,
                onClick = { onOpenUrl(NOOR_WEBSITE_URL) },
                modifier = Modifier.testTag("settings_official_website_button")
            )
            GroupedHairlineDivider()
            GroupedSettingRow(
                title = strings.developerTitle,
                valueText = strings.developerName
            )
            GroupedHairlineDivider()
            DeveloperDuaSettingsSection(
                bannerEnabled = developerDuaBannerEnabled,
                ameenCount = developerDuaAmeenCount,
                onToggleBannerEnabled = onToggleDeveloperDuaBanner,
                onSayAmeen = onSayDeveloperDuaAmeen
            )
            GroupedHairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenUrl(DEVELOPER_INSTAGRAM_URL) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, noorColors.quietBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_dev_instagram_button")
                ) {
                    Text(strings.channelInstagram, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenUrl(DEVELOPER_YOUTUBE_URL) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, noorColors.quietBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_dev_youtube_button")
                ) {
                    Text(strings.channelYoutube, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenUrl(DEVELOPER_TELEGRAM_URL) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, noorColors.quietBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_dev_telegram_button")
                ) {
                    Text(strings.channelTelegram, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            GroupedHairlineDivider()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = onShareApp,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_share_app_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.shareAppTitle, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun SettingsAdvancedSection(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    isBackupBusy: Boolean,
    backupFeedback: String?,
    backupIsError: Boolean,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    quranFontSizeSp: Float,
    onAdjustQuranFontSize: (Float) -> Unit,
    updateState: AppUpdateUiState,
    requiresInstallPermission: Boolean,
    installLaunchFailed: Boolean,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: (File) -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onOpenBrowserDownload: () -> Unit,
    telemetryEnabled: Boolean,
    onSetTelemetryEnabled: (Boolean) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSettingsCard {
            GroupedSettingRow(
                title = strings.sectionAdvanced,
                subtitle = strings.advancedSummaryHint,
                icon = Icons.Rounded.Tune,
                onClick = onToggleExpanded,
                modifier = Modifier.testTag("settings_advanced_toggle"),
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (updateState.checkResult is UpdateCheckResult.Available) {
                            LuminousPillBadge(text = strings.updateBadgeAvailable)
                        }
                        Icon(
                            imageVector = if (expanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = noorColors.textSecondary
                        )
                    }
                }
            )
            AnimatedVisibility(visible = expanded) {
                Column {
                    GroupedHairlineDivider()
                    SettingsBackupRows(
                        isBusy = isBackupBusy,
                        backupFeedback = backupFeedback,
                        backupIsError = backupIsError,
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup
                    )
                    GroupedHairlineDivider()
                    SettingsMushafFontRows(
                        quranFontSizeSp = quranFontSizeSp,
                        onAdjustQuranFontSize = onAdjustQuranFontSize
                    )
                    GroupedHairlineDivider()
                    SettingsUpdateRows(
                        updateState = updateState,
                        requiresInstallPermission = requiresInstallPermission,
                        installLaunchFailed = installLaunchFailed,
                        onCheckUpdates = onCheckUpdates,
                        onDownloadUpdate = onDownloadUpdate,
                        onInstallUpdate = onInstallUpdate,
                        onOpenInstallPermissionSettings = onOpenInstallPermissionSettings,
                        onOpenBrowserDownload = onOpenBrowserDownload
                    )
                    GroupedHairlineDivider()
                    GroupedSwitchRow(
                        title = strings.telemetryTitle,
                        subtitle = strings.telemetrySubtitle,
                        checked = telemetryEnabled,
                        onCheckedChange = onSetTelemetryEnabled,
                        switchTestTag = "settings_telemetry_switch"
                    )
                }
            }
        }
    }
}
