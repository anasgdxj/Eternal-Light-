package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.SmartHapticEngine
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.RecitationRepeatMode
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LiquidGlassBackdropBox
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import java.util.Locale

private val SleepTimerOptionsMinutes = listOf<Int?>(null, 5, 15, 30, 60)

private fun formatMmSs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
}

private fun formatRemainingTimer(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

/**
 * Apple Music-style Floating Global Mini-Player pill positioned above the bottom capsule dock.
 * Tap or swipe up to expand into the full recitation sheet with sleep timer, speed, and repeat controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalMiniRecitationPlayer(
    visible: Boolean,
    recitationState: RecitationState,
    activeSurah: Surah?,
    activeReciter: Reciter,
    sleepTimerRemainingSeconds: Int?,
    onTogglePlayPause: (Surah, Int) -> Unit,
    onNextAyah: (Surah) -> Unit,
    onPreviousAyah: (Surah) -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSelectSleepTimerMinutes: (Int?) -> Unit,
    onOpenInQuran: (Int, Int) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isAr = strings.language == AppLanguage.AR

    var expandedSheet by remember { mutableStateOf(false) }
    var verticalDrag by remember { mutableFloatStateOf(0f) }
    val interactionSource = remember { MutableInteractionSource() }

    AnimatedVisibility(
        visible = visible && activeSurah != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val surah = activeSurah ?: return@AnimatedVisibility
        val isPlaying = recitationState.status == AudioPlaybackStatus.PLAYING
        val isLoading = recitationState.status == AudioPlaybackStatus.LOADING
        val reciter = recitationState.reciter ?: activeReciter

        LiquidGlassBackdropBox(
            isDark = noorColors.isSacredNight,
            baseSurface = MaterialTheme.colorScheme.surface,
            accentColor = noorColors.goldPrimary,
            shape = RoundedCornerShape(20.dp),
            borderWidth = 0.75.dp,
            elevation = 8.dp,
            highlighted = isPlaying,
            enableHoverLift = true,
            interactionSource = interactionSource,
            restBlurRadius = 16.dp,
            hoverBlurRadius = 24.dp,
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (verticalDrag < -40f) {
                                SmartHapticEngine.triggerUiTick(context)
                                expandedSheet = true
                            }
                            verticalDrag = 0f
                        },
                        onDragCancel = { verticalDrag = 0f },
                        onVerticalDrag = { _, dragAmount -> verticalDrag += dragAmount }
                    )
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = noorColors.goldPrimary)
                ) {
                    SmartHapticEngine.triggerUiTick(context)
                    expandedSheet = true
                }
                .testTag("global_mini_recitation_player")
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(noorColors.goldPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = noorColors.goldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "${surah.nameArabic} • ${strings.ayahWord} ${recitationState.ayahNumber}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (sleepTimerRemainingSeconds != null) {
                                "${reciter.nameArabic} • ☾ ${formatRemainingTimer(sleepTimerRemainingSeconds)}"
                            } else {
                                reciter.nameArabic
                            },
                            style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                            color = noorColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            SmartHapticEngine.triggerSelectionClick(context)
                            onTogglePlayPause(surah, recitationState.ayahNumber)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("mini_player_toggle")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) strings.pauseLabel else strings.playLabel,
                            tint = noorColors.goldPrimary
                        )
                    }

                    IconButton(
                        onClick = {
                            SmartHapticEngine.triggerUiTick(context)
                            expandedSheet = true
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = if (isAr) "توسيع المشغّل" else "Expand player",
                            tint = noorColors.textSecondary
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { recitationState.progressFraction.coerceIn(0f, 1f) },
                    color = noorColors.goldPrimary,
                    trackColor = noorColors.subtleDivider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                )
            }
        }
    }

    if (expandedSheet && activeSurah != null) {
        val surah = activeSurah
        val reciter = recitationState.reciter ?: activeReciter
        val isPlaying = recitationState.status == AudioPlaybackStatus.PLAYING
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { expandedSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = noorColors.subtleDivider) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(0.5.dp, noorColors.subtleDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = surah.nameArabic,
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.goldPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = "${strings.ayahWord} ${recitationState.ayahNumber} / ${surah.ayahCount} • ${reciter.nameArabic}",
                            style = MaterialTheme.typography.bodyMedium.tabularNumerals(),
                            color = noorColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = recitationState.progressFraction.coerceIn(0f, 1f),
                        onValueChange = onSeekFraction,
                        colors = SliderDefaults.colors(
                            thumbColor = noorColors.goldPrimary,
                            activeTrackColor = noorColors.goldPrimary,
                            inactiveTrackColor = noorColors.subtleDivider
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatMmSs(recitationState.positionMs),
                            style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                            color = noorColors.textSecondary
                        )
                        Text(
                            text = formatMmSs(recitationState.durationMs),
                            style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                            color = noorColors.textSecondary
                        )
                    }
                }

                // Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            SmartHapticEngine.triggerUiTick(context)
                            onCycleRepeatMode()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        val (repeatIcon, repeatActive) = when (recitationState.repeatMode) {
                            RecitationRepeatMode.NONE -> Icons.Rounded.Repeat to false
                            RecitationRepeatMode.REPEAT_AYAH -> Icons.Rounded.RepeatOne to true
                            RecitationRepeatMode.REPEAT_SURAH -> Icons.Rounded.Repeat to true
                        }
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = "Repeat",
                            tint = if (repeatActive) noorColors.goldPrimary else noorColors.textSecondary
                        )
                    }

                    IconButton(
                        onClick = {
                            SmartHapticEngine.triggerUiTick(context)
                            onPreviousAyah(surah)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = noorColors.textPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = noorColors.goldPrimary,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .clickable {
                                SmartHapticEngine.triggerSelectionClick(context)
                                onTogglePlayPause(surah, recitationState.ayahNumber)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) strings.pauseLabel else strings.playLabel,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            SmartHapticEngine.triggerUiTick(context)
                            onNextAyah(surah)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = noorColors.textPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            SmartHapticEngine.triggerSelectionClick(context)
                            onStop()
                            expandedSheet = false
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = if (isAr) "إيقاف" else "Stop",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Playback Speed Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QuranPlaybackSpeedOptions) { spd ->
                        val selected = kotlin.math.abs(recitationState.playbackSpeed - spd) < 0.05f
                        FilterChip(
                            selected = selected,
                            onClick = {
                                SmartHapticEngine.triggerUiTick(context)
                                onSetSpeed(spd)
                            },
                            label = {
                                Text(
                                    text = formatQuranSpeedLabel(spd),
                                    style = MaterialTheme.typography.labelMedium.tabularNumerals()
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                selectedLabelColor = noorColors.goldPrimary
                            )
                        )
                    }
                }

                // Sleep Timer Row
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (sleepTimerRemainingSeconds != null) {
                                if (isAr) {
                                    "مؤقت النوم (${formatRemainingTimer(sleepTimerRemainingSeconds)})"
                                } else {
                                    "Sleep Timer (${formatRemainingTimer(sleepTimerRemainingSeconds)})"
                                }
                            } else {
                                if (isAr) "مؤقت النوم" else "Sleep Timer"
                            },
                            style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                            color = noorColors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SleepTimerOptionsMinutes) { mins ->
                            val isSelected = if (mins == null) {
                                sleepTimerRemainingSeconds == null
                            } else {
                                sleepTimerRemainingSeconds != null &&
                                    sleepTimerRemainingSeconds in ((mins - 5).coerceAtLeast(1) * 60)..(mins * 60)
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    SmartHapticEngine.triggerUiTick(context)
                                    onSelectSleepTimerMinutes(mins)
                                },
                                label = {
                                    Text(
                                        text = if (mins == null) {
                                            if (isAr) "إيقاف" else "Off"
                                        } else {
                                            if (isAr) "$mins د" else "${mins}m"
                                        },
                                        style = MaterialTheme.typography.labelMedium.tabularNumerals()
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                    selectedLabelColor = noorColors.goldPrimary
                                )
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        SmartHapticEngine.triggerSelectionClick(context)
                        expandedSheet = false
                        onOpenInQuran(surah.id, recitationState.ayahNumber)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (isAr) "الانتقال إلى القراءة في المصحف" else "Open in Mushaf",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
