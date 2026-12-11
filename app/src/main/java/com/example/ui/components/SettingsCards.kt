package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateUiState
import com.example.data.update.UpdateCheckResult
import com.example.domain.engine.AmbientSoundState
import com.example.domain.icons.NoorAppIconStyle
import com.example.ui.icons.NoorIcons
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.NoorUiFont
import com.example.ui.theme.quranVerseTextStyle
import com.example.ui.theme.resolveNoorUiFontFamily
import java.io.File

@Composable
fun SettingsUpdateCard(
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
    val colors = MaterialTheme.colorScheme
    val result = updateState.checkResult
    val hasUpdate = result is UpdateCheckResult.Available

    val statusBadgeText = when {
        updateState.isDownloading -> stringResource(R.string.update_status_downloading)
        updateState.isChecking -> stringResource(R.string.update_status_checking)
        hasUpdate && updateState.verifiedApkFile != null -> stringResource(R.string.update_status_ready)
        hasUpdate -> stringResource(R.string.update_status_available)
        result is UpdateCheckResult.UpToDate -> stringResource(R.string.update_status_current)
        result is UpdateCheckResult.Failed -> stringResource(R.string.update_status_offline)
        else -> stringResource(R.string.update_status_safe)
    }

    SanctuaryCard(
        highlighted = hasUpdate,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = (if (hasUpdate) noorColors.emeraldAccent else noorColors.goldPrimary).copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = stringResource(R.string.settings_updates_content_desc),
                            tint = if (hasUpdate) noorColors.emeraldAccent else noorColors.goldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.settings_updates_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_installed_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
            }
            LuminousPillBadge(
                text = statusBadgeText,
                containerColor = if (hasUpdate) {
                    noorColors.emeraldAccent.copy(alpha = 0.16f)
                } else {
                    noorColors.goldPrimary.copy(alpha = 0.14f)
                },
                contentColor = if (hasUpdate) noorColors.emeraldAccent else noorColors.goldPrimary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (result) {
            null -> Text(
                text = if (updateState.isChecking) {
                    stringResource(R.string.settings_update_verifying)
                } else {
                    stringResource(R.string.settings_update_check_hint)
                },
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.textSecondary
            )

            is UpdateCheckResult.Failed -> Text(
                text = result.reasonArabic,
                style = MaterialTheme.typography.bodySmall,
                color = colors.error
            )

            is UpdateCheckResult.UpToDate -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = noorColors.emeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_update_latest),
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.emeraldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            is UpdateCheckResult.Available -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = noorColors.emeraldSoftContainer.copy(alpha = 0.48f),
                        border = BorderStroke(0.8.dp, noorColors.emeraldAccent.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_update_new_version, result.versionName, result.versionCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = noorColors.emeraldAccent
                                )
                                Text(
                                    text = AppUpdateChecker.formatMegabytesArabic(result.sizeBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = noorColors.textSecondary
                                )
                            }

                            if (result.releaseNotes.isNotBlank()) {
                                Text(
                                    text = result.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textPrimary
                                )
                            }

                            if (result.forceUpdate) {
                                Text(
                                    text = stringResource(R.string.settings_update_required),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = noorColors.goldPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_update_sha),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noorColors.textSecondary
                                )
                            }
                        }
                    }

                    if (updateState.isDownloading) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { updateState.downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = noorColors.emeraldAccent,
                                trackColor = noorColors.subtleDivider
                            )
                            Text(
                                text = stringResource(R.string.settings_update_progress, AppUpdateChecker.formatMegabytesArabic(updateState.downloadedBytes), AppUpdateChecker.formatMegabytesArabic(updateState.totalBytes), (updateState.downloadProgress * 100).toInt()),
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.textSecondary
                            )
                        }
                    }

                    val readyApk = updateState.verifiedApkFile
                    if (readyApk == null) {
                        Button(
                            onClick = onDownloadUpdate,
                            enabled = !updateState.isDownloading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_download_update_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.emeraldAccent,
                                contentColor = colors.onSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (updateState.isDownloading) {
                                    stringResource(R.string.settings_update_downloading_verify)
                                } else {
                                    stringResource(R.string.settings_update_download_verify)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = { onInstallUpdate(readyApk) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_install_update_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.goldPrimary,
                                contentColor = colors.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_update_install, result.versionName),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!updateState.downloadErrorArabic.isNullOrBlank()) {
                        Text(
                            text = updateState.downloadErrorArabic,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error
                        )
                    }

                    if (requiresInstallPermission) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = noorColors.goldPrimary.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, noorColors.goldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_update_permission_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = noorColors.textPrimary
                                )
                                OutlinedButton(
                                    onClick = onOpenInstallPermissionSettings,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_grant_install_permission_button"),
                                    shape = CircleShape
                                ) {
                                    Text(stringResource(R.string.settings_install_permission_button))
                                }
                            }
                        }
                    }

                    if (installLaunchFailed) {
                        Text(
                            text = stringResource(R.string.settings_update_installer_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCheckUpdates,
                enabled = !updateState.isChecking && !updateState.isDownloading,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_check_update_button"),
                shape = CircleShape,
                border = BorderStroke(1.dp, noorColors.glassBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (updateState.isChecking) stringResource(R.string.settings_update_checking) else stringResource(R.string.settings_update_check_now),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onOpenBrowserDownload,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_browser_download_button"),
                shape = CircleShape,
                border = BorderStroke(1.dp, noorColors.glassBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.settings_download_page),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SettingsAppearanceAndFontsCard(
    lightingMode: NoorLightingMode,
    onSelectLightingMode: (NoorLightingMode) -> Unit,
    selectedFontId: String,
    onSelectFont: (String) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val selectedFont = NoorUiFont.fromId(selectedFontId)

    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_appearance_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_appearance_summary),
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.settings_lighting_mode),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = noorColors.goldPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoorLightingMode.entries.forEach { mode ->
                val isSelected = lightingMode == mode
                val icon = when (mode) {
                    NoorLightingMode.SACRED_NIGHT -> Icons.Rounded.NightsStay
                    NoorLightingMode.MORNING_LIGHT -> Icons.Rounded.WbSunny
                    NoorLightingMode.AUTO_TIME -> Icons.Rounded.Brightness4
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) noorColors.goldPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    border = BorderStroke(
                        if (isSelected) 1.3.dp else 0.8.dp,
                        if (isSelected) noorColors.goldPrimary else noorColors.glassBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectLightingMode(mode) }
                        .testTag("settings_lighting_${mode.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = mode.arabicLabel,
                            tint = if (isSelected) noorColors.goldPrimary else noorColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = mode.arabicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) noorColors.textPrimary else noorColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(0.8.dp, noorColors.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_brand_tagline),
                    fontFamily = resolveNoorUiFontFamily(selectedFont.id),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = resolveNoorUiFontFamily(selectedFont.id)
                    ),
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_active_font, selectedFont.labelArabic),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NoorUiFont.entries.forEach { font ->
                val isSelected = selectedFont.id == font.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectFont(font.id) }
                        .testTag("settings_font_${font.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) {
                        noorColors.emeraldSoftContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        if (isSelected) 1.4.dp else 0.8.dp,
                        if (isSelected) noorColors.emeraldAccent else noorColors.glassBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = font.labelArabic,
                                fontFamily = resolveNoorUiFontFamily(font.id),
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = resolveNoorUiFontFamily(font.id)
                                )
                            )
                            Text(
                                text = font.descriptionArabic,
                                style = MaterialTheme.typography.bodySmall,
                                color = noorColors.textSecondary
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = stringResource(R.string.settings_selected_font),
                                tint = noorColors.emeraldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsReadingAndDhikrCard(
    quranFontSizeSp: Float,
    onAdjustQuranFontSize: (Float) -> Unit,
    continuousMushafMode: Boolean,
    onToggleContinuousMushaf: () -> Unit,
    quranSepiaMode: Boolean = false,
    onToggleQuranSepia: () -> Unit = {},
    smartHapticsEnabled: Boolean,
    onSetSmartHapticsEnabled: (Boolean) -> Unit,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onCycleAmbientSoundscape: () -> Unit,
    activeRemindersCount: Int,
    onOpenReminders: () -> Unit
) {
    val noorColors = LocalNoorColors.current

    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_reading_dhikr_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Quran font size stepper + sample
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.50f),
            border = BorderStroke(0.8.dp, noorColors.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_quran_font_size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_font_points, quranFontSizeSp.toInt()),
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.goldPrimary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = noorColors.glassSurface,
                            border = BorderStroke(0.8.dp, noorColors.glassBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(enabled = quranFontSizeSp > 18f) {
                                    onAdjustQuranFontSize(-2f)
                                }
                                .testTag("settings_quran_font_decrease")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.settings_quran_font_decrease),
                                    tint = noorColors.textPrimary
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = noorColors.glassSurface,
                            border = BorderStroke(0.8.dp, noorColors.glassBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(enabled = quranFontSizeSp < 36f) {
                                    onAdjustQuranFontSize(2f)
                                }
                                .testTag("settings_quran_font_increase")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.settings_quran_font_increase),
                                    tint = noorColors.goldPrimary
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "﴿بِسْمِ اللَّهِ الرَّحْمَـٰنِ الرَّحِيمِ﴾",
                    style = quranVerseTextStyle(quranFontSizeSp),
                    color = noorColors.textPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            noorColors.goldPrimary.copy(alpha = 0.06f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Continuous Mushaf Toggle
        SettingsToggleRow(
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            title = stringResource(R.string.settings_quran_continuous_title),
            subtitle = stringResource(R.string.settings_quran_continuous_summary),
            checked = continuousMushafMode,
            onCheckedChange = { onToggleContinuousMushaf() },
            testTag = "settings_continuous_mushaf_switch"
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Warm Paper (Sepia) Toggle
        SettingsToggleRow(
            icon = Icons.Rounded.AutoStories,
            title = stringResource(R.string.settings_quran_warm_title),
            subtitle = stringResource(R.string.settings_quran_warm_summary),
            checked = quranSepiaMode,
            onCheckedChange = { onToggleQuranSepia() },
            testTag = "settings_quran_sepia_switch"
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Smart Haptics Toggle
        SettingsToggleRow(
            icon = Icons.Rounded.Vibration,
            title = stringResource(R.string.settings_smart_haptics_title),
            subtitle = stringResource(R.string.settings_smart_haptics_summary),
            checked = smartHapticsEnabled,
            onCheckedChange = onSetSmartHapticsEnabled,
            testTag = "settings_smart_haptics_switch"
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Ambient soundscape & reminders quick controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AmbientSoundControlPill(
                soundState = ambientSoundState,
                onToggleMute = onToggleAmbientMute,
                onCycleSoundscape = onCycleAmbientSoundscape
            )

            OutlinedButton(
                onClick = onOpenReminders,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_open_reminders_button"),
                shape = CircleShape,
                border = BorderStroke(1.dp, noorColors.glassBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = stringResource(R.string.settings_manage_reminders),
                    tint = noorColors.goldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (activeRemindersCount > 0) stringResource(R.string.settings_reminders_count, activeRemindersCount) else stringResource(R.string.reminders_button_title),
                    color = noorColors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val noorColors = LocalNoorColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
        border = BorderStroke(0.8.dp, noorColors.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) noorColors.emeraldAccent else noorColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                    checkedTrackColor = noorColors.emeraldAccent
                )
            )
        }
    }
}

@Composable
fun SettingsTelemetryCard(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_privacy_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_privacy_basic),
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_privacy_optional),
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))
        SettingsToggleRow(
            icon = Icons.Rounded.Security,
            title = stringResource(if (enabled) R.string.settings_telemetry_enabled_title else R.string.settings_telemetry_disabled_title),
            subtitle = stringResource(if (enabled) R.string.settings_telemetry_enabled_summary else R.string.settings_telemetry_disabled_summary),
            checked = enabled,
            onCheckedChange = onEnabledChange,
            testTag = "settings_telemetry_opt_in_switch"
        )
    }
}

@Composable
fun SettingsBackupCard(
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    backupFeedback: String? = null,
    backupIsError: Boolean = false
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = noorColors.emeraldAccent.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Backup,
                        contentDescription = null,
                        tint = noorColors.emeraldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_backup_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_backup_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onExportBackup,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_export_backup_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = noorColors.emeraldAccent,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Backup,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_backup_export), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onImportBackup,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("settings_import_backup_button"),
                shape = CircleShape,
                border = BorderStroke(1.dp, noorColors.glassBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_backup_import), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (!backupFeedback.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = backupFeedback,
                style = MaterialTheme.typography.bodySmall,
                color = if (backupIsError) MaterialTheme.colorScheme.error else noorColors.emeraldAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SettingsAppIconCard(
    activeIconStyle: NoorAppIconStyle,
    onSelectIconStyle: (NoorAppIconStyle) -> Unit,
    iconFeedback: String? = null
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = noorColors.goldPrimary.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = NoorIcons.PortalMihrab,
                        contentDescription = null,
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_app_icon_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_app_icon_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoorAppIconStyle.entries.forEach { style ->
                val isSelected = style == activeIconStyle
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) {
                        noorColors.goldPrimary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 0.8.dp,
                        if (isSelected) noorColors.goldPrimary else noorColors.glassBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectIconStyle(style) }
                        .testTag("settings_icon_style_${style.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(noorColors.emeraldSoftContainer),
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
                                contentDescription = style.titleArabic,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        Text(
                            text = style.titleArabic,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) noorColors.goldPrimary else noorColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = style.subtitleArabic,
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (!iconFeedback.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = iconFeedback,
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.emeraldAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}


