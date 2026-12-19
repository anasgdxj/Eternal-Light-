package com.example.ui.screens.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.SmartHapticEngine
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ThemeModeToggleChip
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.tabularNumerals

@Composable
internal fun SurahReaderTopBar(
    surah: Surah,
    currentJuz: Int,
    visibleAyahNumber: Int,
    readingProgressFraction: Float,
    continuousMushafMode: Boolean,
    quranSepiaMode: Boolean,
    quranFontSizeSp: Float,
    hideWordsForHifzTest: Boolean,
    showReadingToolsTray: Boolean,
    copiedFeedback: String?,
    bookmarkedCount: Int,
    activeReciter: Reciter,
    favoriteReciters: List<Reciter>,
    lightingMode: NoorLightingMode,
    ambientSoundState: AmbientSoundState,
    onBack: () -> Unit,
    onToggleReadingMode: () -> Unit,
    onOpenJumpSheet: () -> Unit,
    onEnterImmersiveMode: () -> Unit,
    onToggleReadingToolsTray: () -> Unit,
    onOpenBookmarksSheet: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleAmbientMute: () -> Unit,
    onCycleLightingMode: () -> Unit,
    onToggleHifzQuiz: () -> Unit,
    onToggleQuranSepia: () -> Unit,
    onOpenReciterPicker: () -> Unit,
    onSelectReciter: (Reciter) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    Surface(
        color = if (quranSepiaMode) noorColors.quietSurface else MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, noorColors.quietBorder)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("surah_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = noorColors.textPrimary
                        )
                    }
                    Column {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = surah.nameArabic,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.goldPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${strings.juzWord} $currentJuz • ${surah.revelationTypeArabic} • ${surah.ayahCount}",
                            style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                            color = noorColors.textSecondary,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (continuousMushafMode) {
                            noorColors.goldPrimary.copy(alpha = 0.16f)
                        } else {
                            noorColors.subtleDivider
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                SmartHapticEngine.triggerUiTick(context)
                                onToggleReadingMode()
                            }
                            .testTag("reader_mode_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (continuousMushafMode) Icons.Rounded.MenuBook else Icons.Rounded.ViewAgenda,
                                contentDescription = strings.connectedMushafTitle,
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            val modeLabel = if (strings.language == AppLanguage.AR) {
                                if (continuousMushafMode) "المصحف" else "البطاقات"
                            } else {
                                if (continuousMushafMode) "Mushaf" else "Cards"
                            }
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.goldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenJumpSheet,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("jump_to_ayah_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FindInPage,
                            contentDescription = strings.ayahWord,
                            tint = noorColors.textSecondary
                        )
                    }

                    IconButton(
                        onClick = onEnterImmersiveMode,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reader_immersive_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = strings.enterSanctuary,
                            tint = noorColors.goldPrimary
                        )
                    }

                    IconButton(
                        onClick = onToggleReadingToolsTray,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reader_tools_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = strings.sectionAppearance,
                            tint = if (showReadingToolsTray) noorColors.goldPrimary else noorColors.textPrimary
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { readingProgressFraction },
                color = noorColors.goldPrimary,
                trackColor = noorColors.subtleDivider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pctSuffix = if (strings.language == AppLanguage.AR) "٪" else "%"
                Text(
                    text = "${strings.ayahWord} $visibleAyahNumber / ${surah.ayahCount} (${(readingProgressFraction * 100).toInt()}$pctSuffix)",
                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                    color = noorColors.textSecondary
                )
                if (copiedFeedback != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = copiedFeedback,
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.goldPrimary
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = noorColors.subtleDivider,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenBookmarksSheet)
                            .testTag("open_bookmarks_sheet")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = null,
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${strings.bookmarkLabel} ($bookmarkedCount)",
                                style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                color = noorColors.textPrimary
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showReadingToolsTray) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAdjustFontSize(-2f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("quran_font_decrease")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = strings.textSizeSmall, tint = noorColors.textPrimary)
                            }
                            Text(
                                text = "${quranFontSizeSp.toInt()}sp",
                                style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                                color = noorColors.goldPrimary
                            )
                            IconButton(
                                onClick = { onAdjustFontSize(2f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("quran_font_increase")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.textSizeLarge, tint = noorColors.textPrimary)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AmbientSoundControlPill(
                                soundState = ambientSoundState,
                                onToggleMute = onToggleAmbientMute,
                                compact = true
                            )
                            ThemeModeToggleChip(
                                lightingMode = lightingMode,
                                onCycleMode = onCycleLightingMode
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = hideWordsForHifzTest,
                            onClick = onToggleHifzQuiz,
                            leadingIcon = {
                                Icon(
                                    imageVector = if (hideWordsForHifzTest) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (strings.language == AppLanguage.AR) {
                                        if (hideWordsForHifzTest) "إظهار الحفظ" else "اختبار الحفظ"
                                    } else {
                                        if (hideWordsForHifzTest) "Show Text" else "Hifz Quiz"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                selectedLabelColor = noorColors.goldPrimary
                            )
                        )

                        FilterChip(
                            selected = quranSepiaMode,
                            onClick = onToggleQuranSepia,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (strings.language == AppLanguage.AR) "ورقي دافئ" else "Sepia Paper",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("quran_sepia_toggle")
                        )

                        TextButton(
                            onClick = onOpenReciterPicker,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reciter_picker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = activeReciter.nameArabic.removePrefix("الشيخ "),
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.goldPrimary
                            )
                        }
                    }

                    if (favoriteReciters.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(favoriteReciters, key = { it.id }) { fav ->
                                val selected = fav.id == activeReciter.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectReciter(fav) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = noorColors.goldPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = fav.nameArabic.removePrefix("الشيخ "),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                        selectedLabelColor = noorColors.goldPrimary
                                    ),
                                    modifier = Modifier.testTag("fav_reciter_chip_${fav.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SurahImmersiveStatusBar(
    surahNameArabic: String,
    visibleAyahNumber: Int,
    readingProgressFraction: Float,
    onExitImmersive: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    Column(modifier = Modifier.fillMaxWidth()) {
        LinearProgressIndicator(
            progress = { readingProgressFraction },
            color = noorColors.goldPrimary,
            trackColor = noorColors.subtleDivider,
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$surahNameArabic • ${strings.ayahWord} $visibleAyahNumber",
                style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                color = noorColors.goldPrimary
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = noorColors.quietSurface,
                border = BorderStroke(0.8.dp, noorColors.goldPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onExitImmersive)
                    .testTag("reader_exit_immersive_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = strings.close,
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (strings.language == AppLanguage.AR) "إظهار الأدوات" else "Show Controls",
                        style = MaterialTheme.typography.labelSmall,
                        color = noorColors.goldPrimary
                    )
                }
            }
        }
    }
}
