package com.example.ui.screens.portal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.domain.model.DhikrPreset
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.PortalQuickSearchSection
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.ThemeModeToggleChip
import com.example.ui.icons.NoorIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.SanctuaryIntentRoute
import com.example.ui.theme.AnasqorLargeTitleHeader
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode

@Composable
fun PortalHeaderSection(
    prayerSchedule: PrayerSchedule,
    lightingMode: NoorLightingMode,
    isHeaderCollapsed: Boolean,
    ambientSoundState: AmbientSoundState,
    activeRemindersCount: Int,
    hasAvailableUpdate: Boolean,
    searchQuery: String,
    surahs: List<Surah>,
    onSearchQueryChange: (String) -> Unit,
    onCycleLightingMode: () -> Unit,
    onToggleAmbientMute: () -> Unit,
    onCycleAmbientSoundscape: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuickSearchSurah: (Int, Int) -> Unit,
    onOpenQuickSearchDhikr: (DhikrPreset) -> Unit,
    onOpenQuickSearchKnowledge: (String) -> Unit,
    onOpenAsmaAllah: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AnasqorLargeTitleHeader(
            title = strings.appName,
            subtitle = "${prayerSchedule.hijriDateArabic} • ${strings.skyMoodLabel(noorColors.skyMood)}",
            isCollapsed = isHeaderCollapsed,
            trailingActions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("portal_settings_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = NoorIcons.IslamicRosetteSettings,
                            contentDescription = if (hasAvailableUpdate) {
                                strings.settingsUpdateAvailableDesc
                            } else {
                                strings.settingsLabel
                            },
                            tint = noorColors.textPrimary
                        )
                        if (hasAvailableUpdate) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(noorColors.goldPrimary)
                            )
                        }
                    }
                }
                ThemeModeToggleChip(
                    lightingMode = lightingMode,
                    onCycleMode = onCycleLightingMode
                )
            }
        )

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
            RemindersBadgeButton(
                activeCount = activeRemindersCount,
                onClick = onOpenReminders
            )
        }

        PortalQuickSearchSection(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            surahs = surahs,
            onOpenSurahAyah = onOpenQuickSearchSurah,
            onOpenDhikrPreset = onOpenQuickSearchDhikr,
            onOpenKnowledgeSearch = onOpenQuickSearchKnowledge,
            onOpenAsmaAllah = onOpenAsmaAllah
        )
    }
}
