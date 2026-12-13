package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateUiState
import com.example.data.update.UpdateCheckResult
import com.example.domain.icons.NoorAppIconStyle
import com.example.membership.MembershipCachePolicy
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorUiFont
import com.example.ui.theme.quranVerseTextStyle
import com.example.ui.theme.tabularNumerals
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsFontAndIconDrawer(
    selectedFontId: String,
    onSelectFont: (String) -> Unit,
    activeIconStyle: NoorAppIconStyle,
    onSelectIconStyle: (NoorAppIconStyle) -> Unit,
    iconFeedback: String?,
    isPlusActive: Boolean = true,
    onRequirePlus: () -> Unit = {}
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val secondaryFonts = NoorUiFont.entries.filter { it != NoorUiFont.IBM_PLEX }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.moreFontsTitle,
            style = MaterialTheme.typography.labelLarge,
            color = noorColors.textSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoorUiFont.entries.forEach { font ->
                val selected = font.id == selectedFontId
                val locked = !MembershipCachePolicy.isFontAllowed(font.id, isPlusActive)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) noorColors.goldPrimary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, if (selected) noorColors.goldPrimary else noorColors.glassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (locked) onRequirePlus() else onSelectFont(font.id)
                        }
                        .testTag("settings_font_chip_${font.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        } else if (locked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "PLUS",
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (font in secondaryFonts) strings.fontLabel(font) else font.labelArabic,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else noorColors.textPrimary
                        )
                        if (locked) {
                            Text(
                                text = "PLUS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.goldPrimary
                            )
                        }
                    }
                }
            }
        }

        GroupedHairlineDivider(insetStart = 0.dp)

        Text(
            text = strings.appIconTitle,
            style = MaterialTheme.typography.labelLarge,
            color = noorColors.textSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoorAppIconStyle.entries.forEach { style ->
                val selected = style == activeIconStyle
                val locked = !MembershipCachePolicy.isAppIconAllowed(style, isPlusActive)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        noorColors.goldPrimary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        width = if (selected) 1.25.dp else 0.75.dp,
                        color = if (selected) noorColors.goldPrimary else noorColors.glassBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (locked) onRequirePlus() else onSelectIconStyle(style)
                        }
                        .testTag("settings_app_icon_${style.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            style.previewBgRes?.let { bg ->
                                Image(
                                    painter = painterResource(id = bg),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            Image(
                                painter = painterResource(id = style.previewFgRes),
                                contentDescription = strings.iconTitle(style),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        Text(
                            text = if (locked) "${strings.iconTitle(style)} • PLUS" else strings.iconTitle(style),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) noorColors.goldPrimary else noorColors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (!iconFeedback.isNullOrBlank()) {
            Text(
                text = iconFeedback,
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.goldPrimary
            )
        }
    }
}

@Composable
fun SettingsBackupRows(
    isBusy: Boolean,
    backupFeedback: String?,
    backupIsError: Boolean,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = strings.backupRestoreTitle,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = noorColors.textPrimary
        )
        Text(
            text = strings.backupRestoreSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )

        if (isBusy) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = noorColors.goldPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.backupLoadingMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onExportBackup,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, noorColors.glassBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_export_backup_button")
            ) {
                Text(strings.exportBackupButton, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onImportBackup,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, noorColors.glassBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_import_backup_button")
            ) {
                Text(strings.importBackupButton, style = MaterialTheme.typography.labelLarge)
            }
        }

        if (!backupFeedback.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (backupIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (backupIsError) MaterialTheme.colorScheme.error else noorColors.goldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = backupFeedback,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (backupIsError) MaterialTheme.colorScheme.error else noorColors.textPrimary
                )
            }
        }
    }
}

@Composable
fun SettingsMushafFontRows(
    quranFontSizeSp: Float,
    onAdjustQuranFontSize: (Float) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.mushafFontSizeTitle,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = noorColors.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { onAdjustQuranFontSize((quranFontSizeSp - 2f).coerceAtLeast(18f)) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quran_font_decrease_button")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "-", tint = noorColors.textPrimary)
                }
                Text(
                    text = "${quranFontSizeSp.toInt()} pt",
                    style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                    color = noorColors.goldPrimary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { onAdjustQuranFontSize((quranFontSizeSp + 2f).coerceAtMost(36f)) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quran_font_increase_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "+", tint = noorColors.textPrimary)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(0.6.dp, noorColors.subtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = strings.mushafFontPreviewVerse,
                    style = quranVerseTextStyle(quranFontSizeSp),
                    color = noorColors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun SettingsUpdateRows(
    updateState: AppUpdateUiState,
    requiresInstallPermission: Boolean,
    installLaunchFailed: Boolean,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: (File) -> Unit,
    onOpenInstallPermissionSettings: () -> Unit,
    onOpenBrowserDownload: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val result = updateState.checkResult
    val hasUpdate = result is UpdateCheckResult.Available

    val statusText = when {
        updateState.isDownloading -> strings.updateBadgeDownloading
        updateState.isChecking -> strings.updateBadgeChecking
        hasUpdate && updateState.verifiedApkFile != null -> strings.updateBadgeReady
        hasUpdate -> strings.updateBadgeAvailable
        result is UpdateCheckResult.UpToDate -> strings.updateBadgeUpToDate
        result is UpdateCheckResult.Failed -> strings.updateBadgeOffline
        else -> strings.updateBadgeAuto
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.updatesTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = noorColors.textPrimary
                )
                Text(
                    text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                    color = noorColors.textSecondary
                )
            }
            LuminousPillBadge(
                text = statusText,
                containerColor = if (hasUpdate) noorColors.goldPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (hasUpdate) noorColors.goldPrimary else noorColors.textSecondary
            )
        }

        when (result) {
            null -> {
                if (updateState.isChecking) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = noorColors.goldPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.updateCheckingMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.textSecondary
                        )
                    }
                } else {
                    Text(
                        text = strings.updateIdleMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
            }

            is UpdateCheckResult.Failed -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = result.reasonArabic,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UpdateCheckResult.UpToDate -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.updateUpToDateMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textPrimary
                    )
                }
            }

            is UpdateCheckResult.Available -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${strings.updateAvailablePrefix}: ${result.versionName} (${AppUpdateChecker.formatMegabytesArabic(result.sizeBytes)})",
                        style = MaterialTheme.typography.bodyMedium.tabularNumerals(),
                        fontWeight = FontWeight.SemiBold,
                        color = noorColors.goldPrimary
                    )
                    if (result.releaseNotes.isNotBlank()) {
                        Text(
                            text = result.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.textPrimary
                        )
                    }
                    if (result.forceUpdate) {
                        Text(
                            text = strings.updateMandatoryNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = strings.updateShaNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = noorColors.textSecondary
                    )
                }
            }
        }

        if (updateState.isDownloading) {
            LinearProgressIndicator(
                progress = { updateState.downloadProgress },
                color = noorColors.goldPrimary,
                trackColor = noorColors.subtleDivider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .testTag("update_download_progress")
            )
        }

        updateState.downloadErrorArabic?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (requiresInstallPermission) {
            Text(
                text = strings.updatePermissionHint,
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.goldPrimary
            )
        }

        if (installLaunchFailed) {
            Text(
                text = strings.updateInstallFailedHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val verifiedApk = updateState.verifiedApkFile
            if (hasUpdate && verifiedApk != null) {
                Button(
                    onClick = {
                        if (requiresInstallPermission) onOpenInstallPermissionSettings()
                        else onInstallUpdate(verifiedApk)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("install_update_button")
                ) {
                    Text(
                        text = if (requiresInstallPermission) strings.updatePermissionButton else strings.updateInstallButton,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (hasUpdate && !updateState.isDownloading) {
                Button(
                    onClick = onDownloadUpdate,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("download_update_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.updateDownloadButton, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(
                    onClick = onCheckUpdates,
                    enabled = !updateState.isChecking && !updateState.isDownloading,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, noorColors.glassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("check_updates_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.updateCheckNowButton)
                }
            }

            if (hasUpdate || updateState.downloadErrorArabic != null || installLaunchFailed) {
                OutlinedButton(
                    onClick = onOpenBrowserDownload,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, noorColors.glassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_browser_download_button")
                ) {
                    Text(strings.updateBrowserButton)
                }
            }
        }
    }
}
