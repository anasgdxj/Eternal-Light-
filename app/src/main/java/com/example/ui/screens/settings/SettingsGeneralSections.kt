package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.domain.icons.NoorAppIconStyle
import com.example.membership.MembershipEffectiveStatus
import com.example.membership.MembershipUiState
import com.example.ui.components.EditorialSegmentedControl
import com.example.ui.components.GroupedHairlineDivider
import com.example.ui.components.GroupedSectionHeader
import com.example.ui.components.GroupedSettingRow
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.GroupedSwitchRow
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SettingsFontAndIconDrawer
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.NoorUiFont
import com.example.ui.theme.resolveIsSacredNight

@Composable
internal fun SettingsMembershipSection(
    appLanguage: AppLanguage,
    membershipState: MembershipUiState,
    onOpenAnasqorPlus: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val badgeText = when (membershipState.effectiveStatus) {
        MembershipEffectiveStatus.ACTIVE -> strings.plusStatusActiveBadge
        MembershipEffectiveStatus.EXPIRED -> strings.plusStatusExpiredBadge
        MembershipEffectiveStatus.REVOKED -> strings.plusStatusRevokedBadge
        MembershipEffectiveStatus.DISABLED -> strings.plusStatusDisabledBadge
        MembershipEffectiveStatus.FREE -> strings.plusStatusFreeBadge
    }
    val subtitle = if (membershipState.isSignedIn) {
        "${membershipState.email} • ${if (appLanguage == AppLanguage.AR) membershipState.planNameAr else membershipState.planNameEn}"
    } else if (membershipState.isPlusActive) {
        strings.plusSettingsSubtitleActive
    } else {
        strings.plusSettingsSubtitleFree
    }
    GroupedSettingsCard {
        GroupedSettingRow(
            title = strings.plusSettingsTitle,
            subtitle = subtitle,
            icon = Icons.Rounded.WorkspacePremium,
            showChevron = true,
            onClick = onOpenAnasqorPlus,
            modifier = Modifier.testTag("settings_open_plus_row"),
            trailingContent = {
                LuminousPillBadge(
                    text = badgeText,
                    containerColor = if (membershipState.isPlusActive) {
                        noorColors.goldPrimary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (membershipState.isPlusActive) {
                        noorColors.goldPrimary
                    } else {
                        noorColors.textSecondary
                    }
                )
            }
        )
    }
}

@Composable
internal fun SettingsLanguageSection(
    appLanguage: AppLanguage,
    onSelectAppLanguage: (AppLanguage) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSectionHeader(title = strings.sectionLanguage)
        GroupedSettingsCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.languageDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
                EditorialSegmentedControl(
                    options = listOf(AppLanguage.AR.displayLabel, AppLanguage.EN.displayLabel),
                    selectedIndex = if (appLanguage == AppLanguage.AR) 0 else 1,
                    onSelect = { index ->
                        onSelectAppLanguage(if (index == 0) AppLanguage.AR else AppLanguage.EN)
                    },
                    testTagPrefix = "settings_language_segmented"
                )
            }
        }
    }
}

@Composable
internal fun SettingsAppearanceSection(
    selectedFontId: String,
    onSelectFont: (String) -> Unit,
    lightingMode: NoorLightingMode,
    onSelectLightingMode: (NoorLightingMode) -> Unit,
    textScaleLabels: List<String>,
    textScalePresets: List<Float>,
    selectedScaleIndex: Int,
    onSelectUiTextScale: (Float) -> Unit,
    appearanceAdvancedExpanded: Boolean,
    onToggleAppearanceAdvanced: () -> Unit,
    activeIconStyle: NoorAppIconStyle,
    onSelectIconStyle: (NoorAppIconStyle) -> Unit,
    iconFeedback: String?,
    isPlusActive: Boolean,
    onOpenAnasqorPlus: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isDarkEffective = resolveIsSacredNight(lightingMode)
    val activeFont = NoorUiFont.fromId(selectedFontId)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSectionHeader(title = strings.sectionAppearance)
        GroupedSettingsCard {
            GroupedSwitchRow(
                title = strings.darkModeTitle,
                subtitle = when (lightingMode) {
                    NoorLightingMode.SACRED_NIGHT -> strings.darkModeSubtitleDark
                    NoorLightingMode.MORNING_LIGHT -> strings.darkModeSubtitleLight
                    NoorLightingMode.AUTO_TIME -> strings.darkModeSubtitleAuto
                },
                checked = isDarkEffective,
                onCheckedChange = { dark ->
                    onSelectLightingMode(
                        if (dark) NoorLightingMode.SACRED_NIGHT else NoorLightingMode.MORNING_LIGHT
                    )
                },
                icon = Icons.Rounded.DarkMode,
                switchTestTag = "settings_dark_mode_switch"
            )
            GroupedHairlineDivider()
            GroupedSwitchRow(
                title = strings.followTimeOfDayTitle,
                checked = lightingMode == NoorLightingMode.AUTO_TIME,
                onCheckedChange = { auto ->
                    onSelectLightingMode(
                        if (auto) NoorLightingMode.AUTO_TIME
                        else if (isDarkEffective) NoorLightingMode.SACRED_NIGHT
                        else NoorLightingMode.MORNING_LIGHT
                    )
                },
                icon = Icons.Rounded.Brightness4,
                switchTestTag = "settings_auto_time_switch"
            )
            GroupedHairlineDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.textSizeTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = noorColors.textPrimary
                )
                EditorialSegmentedControl(
                    options = textScaleLabels,
                    selectedIndex = selectedScaleIndex,
                    onSelect = { idx -> onSelectUiTextScale(textScalePresets[idx]) },
                    testTagPrefix = "settings_text_scale"
                )
            }
            GroupedHairlineDivider()
            GroupedSettingRow(
                title = strings.primaryFontTitle,
                valueText = strings.fontLabel(activeFont),
                icon = Icons.Rounded.FontDownload,
                accentValue = activeFont == NoorUiFont.IBM_PLEX,
                onClick = { onSelectFont(NoorUiFont.IBM_PLEX.id) }
            )
            GroupedHairlineDivider()
            GroupedSettingRow(
                title = strings.appearanceAdvancedRow,
                icon = Icons.Rounded.Tune,
                onClick = onToggleAppearanceAdvanced,
                modifier = Modifier.testTag("settings_appearance_advanced_toggle"),
                trailingContent = {
                    Icon(
                        imageVector = if (appearanceAdvancedExpanded) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.ExpandMore
                        },
                        contentDescription = null,
                        tint = noorColors.textSecondary
                    )
                }
            )
            AnimatedVisibility(visible = appearanceAdvancedExpanded) {
                Column {
                    GroupedHairlineDivider()
                    SettingsFontAndIconDrawer(
                        selectedFontId = selectedFontId,
                        onSelectFont = onSelectFont,
                        activeIconStyle = activeIconStyle,
                        onSelectIconStyle = onSelectIconStyle,
                        iconFeedback = iconFeedback,
                        isPlusActive = isPlusActive,
                        onRequirePlus = onOpenAnasqorPlus
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsReadingDhikrSection(
    appLanguage: AppLanguage,
    continuousMushafMode: Boolean,
    onToggleContinuousMushaf: () -> Unit,
    quranSepiaMode: Boolean,
    onToggleQuranSepia: () -> Unit,
    smartHapticsEnabled: Boolean,
    onSetSmartHapticsEnabled: (Boolean) -> Unit,
    onOpenBlurShield: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSectionHeader(title = strings.sectionReadingDhikr)
        GroupedSettingsCard {
            GroupedSwitchRow(
                title = strings.connectedMushafTitle,
                subtitle = strings.connectedMushafSubtitle,
                checked = continuousMushafMode,
                onCheckedChange = { onToggleContinuousMushaf() },
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                switchTestTag = "settings_continuous_mushaf_switch"
            )
            GroupedHairlineDivider()
            GroupedSwitchRow(
                title = strings.mushafPaperModeTitle,
                subtitle = strings.mushafPaperModeSubtitle,
                checked = quranSepiaMode,
                onCheckedChange = { onToggleQuranSepia() },
                icon = Icons.Rounded.AutoStories,
                switchTestTag = "settings_quran_sepia_switch"
            )
            GroupedHairlineDivider()
            GroupedSwitchRow(
                title = strings.tasbihHapticsTitle,
                subtitle = strings.tasbihHapticsSubtitle,
                checked = smartHapticsEnabled,
                onCheckedChange = onSetSmartHapticsEnabled,
                icon = Icons.Rounded.Vibration,
                switchTestTag = "settings_smart_haptics_switch"
            )
            GroupedHairlineDivider()
            GroupedSettingRow(
                title = if (appLanguage == AppLanguage.AR) "درع التغبيش الذكي (Smart Blur Shield)" else "Smart Blur Shield",
                subtitle = if (appLanguage == AppLanguage.AR) {
                    "حماية البصر والتركيز فوق التطبيقات محلياً ١٠٠٪"
                } else {
                    "100% on-device gaze & focus protection across apps"
                },
                icon = Icons.Rounded.Shield,
                showChevron = true,
                onClick = onOpenBlurShield,
                modifier = Modifier.testTag("settings_open_blur_shield_row")
            )
        }
    }
}

@Composable
internal fun SettingsNotificationsSoundSection(
    activeRemindersCount: Int,
    onOpenReminders: () -> Unit,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onCycleAmbientSoundscape: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isSoundOn = !ambientSoundState.isMuted
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GroupedSectionHeader(title = strings.sectionNotificationsSound)
        GroupedSettingsCard {
            GroupedSettingRow(
                title = strings.remindersRowTitle,
                valueText = if (activeRemindersCount > 0) {
                    "$activeRemindersCount ${strings.remindersRowActiveFormat}"
                } else {
                    strings.remindersRowNone
                },
                accentValue = activeRemindersCount > 0,
                icon = Icons.Rounded.NotificationsNone,
                showChevron = true,
                onClick = onOpenReminders,
                modifier = Modifier.testTag("settings_open_reminders_row")
            )
            GroupedHairlineDivider()
            GroupedSwitchRow(
                title = strings.quietAmbientTitle,
                subtitle = if (isSoundOn) {
                    "${strings.quietAmbientSubtitleOn} • ${strings.soundscapeTitle(ambientSoundState.soundscape)}"
                } else {
                    strings.quietAmbientSubtitleOff
                },
                checked = isSoundOn,
                onCheckedChange = { onToggleAmbientMute() },
                icon = if (isSoundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                switchTestTag = "settings_ambient_mute_switch"
            )
            AnimatedVisibility(visible = isSoundOn) {
                Column {
                    GroupedHairlineDivider()
                    GroupedSettingRow(
                        title = strings.cycleAmbientButton,
                        valueText = strings.soundscapeTitle(ambientSoundState.soundscape),
                        accentValue = true,
                        showChevron = true,
                        onClick = onCycleAmbientSoundscape,
                        modifier = Modifier.testTag("settings_ambient_cycle_row")
                    )
                }
            }
        }
    }
}
