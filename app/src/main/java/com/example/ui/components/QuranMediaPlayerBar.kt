package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.RecitationRepeatMode
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

val QuranPlaybackSpeedOptions = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

fun formatQuranSpeedLabel(speed: Float): String {
    return when {
        abs(speed - 0.5f) < 0.05f -> "٠.٥×"
        abs(speed - 0.75f) < 0.05f -> "٠.٧٥×"
        abs(speed - 1.25f) < 0.05f -> "١.٢٥×"
        abs(speed - 1.5f) < 0.05f -> "١.٥×"
        abs(speed - 2.0f) < 0.05f -> "٢.٠×"
        else -> "١.٠×"
    }
}

private fun formatDurationMmSs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

@Composable
fun QuranIndexMiniMediaPlayer(
    activeSurah: Surah,
    activeReciter: Reciter,
    recitationState: RecitationState,
    playbackSpeed: Float,
    onPlayOrToggle: () -> Unit,
    onStop: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onOpenReciterPicker: () -> Unit,
    onOpenSurah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isPlaying = recitationState.status == AudioPlaybackStatus.PLAYING
    val isActive = recitationState.status != AudioPlaybackStatus.IDLE
    var showSpeedRow by remember { mutableStateOf(false) }

    SanctuaryCard(
        highlighted = isActive,
        modifier = modifier
            .fillMaxWidth()
            .testTag("quran_index_media_player")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = noorColors.goldPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayOrToggle)
                    .testTag("index_player_play_pause")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (recitationState.status == AudioPlaybackStatus.LOADING) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) strings.pauseLabel else strings.playLabel,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenSurah)
            ) {
                Text(
                    text = if (isActive) {
                        "${activeSurah.nameArabic} • ${strings.ayahWord} ${recitationState.ayahNumber}"
                    } else {
                        activeSurah.nameArabic
                    },
                    style = MaterialTheme.typography.titleMedium.tabularNumerals(),
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activeReciter.nameArabic} • ${activeReciter.sourceAttributionArabic}",
                    style = MaterialTheme.typography.labelSmall,
                    color = noorColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (showSpeedRow) noorColors.goldPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showSpeedRow = !showSpeedRow }
                    .testTag("index_player_speed_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatQuranSpeedLabel(playbackSpeed),
                        style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                        color = noorColors.goldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(
                onClick = onOpenReciterPicker,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("index_player_reciter_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = strings.quranFilterRecitations,
                    tint = noorColors.textSecondary
                )
            }

            if (isActive) {
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("index_player_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = strings.pauseLabel,
                        tint = noorColors.textSecondary
                    )
                }
            }
        }

        AnimatedVisibility(visible = showSpeedRow) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(QuranPlaybackSpeedOptions) { preset ->
                    val selected = abs(playbackSpeed - preset) < 0.05f
                    FilterChip(
                        selected = selected,
                        onClick = { onSetSpeed(preset) },
                        label = {
                            Text(
                                text = formatQuranSpeedLabel(preset),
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
    }
}

@Composable
fun QuranInteractiveMediaPlayerDock(
    surah: Surah,
    activeReciter: Reciter,
    recitationState: RecitationState,
    playbackSpeed: Float,
    hideWordsForHifzTest: Boolean,
    onToggleHideWordsForHifzTest: () -> Unit,
    onUpdateHifzLoop: (enabled: Boolean, startAyah: Int, endAyah: Int, repeatPerAyah: Int) -> Unit,
    onPlayOrToggleAyah: (Int) -> Unit,
    onPlayNextAyah: () -> Unit,
    onPlayPreviousAyah: () -> Unit,
    onSeek: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onStop: () -> Unit,
    onOpenReciterPicker: () -> Unit,
    audioDownloadState: QuranAudioDownloadState,
    onDownloadSurahAudio: () -> Unit,
    onCancelSurahAudioDownload: () -> Unit,
    onDeleteSurahAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    var isExpanded by remember { mutableStateOf(false) }
    var showSpeedStrip by remember { mutableStateOf(false) }
    var showHifzStrip by remember { mutableStateOf(false) }

    val hifz = recitationState.hifzLoop
    val isCurrentSurah = recitationState.surahId == surah.id &&
        recitationState.status != AudioPlaybackStatus.IDLE
    val currentAyahNum = if (isCurrentSurah) recitationState.ayahNumber else 1
    val isPlaying = isCurrentSurah && recitationState.status == AudioPlaybackStatus.PLAYING
    val isLoading = isCurrentSurah && recitationState.status == AudioPlaybackStatus.LOADING

    val downloadMatchesCurrent = audioDownloadState.surahId == surah.id &&
        audioDownloadState.reciterId == activeReciter.id
    val downloadedAyahs = if (downloadMatchesCurrent) audioDownloadState.downloadedAyahs else 0
    val isDownloadingThisSurah = downloadMatchesCurrent && audioDownloadState.isDownloading
    val isDownloadingAnotherSurah = audioDownloadState.isDownloading && !downloadMatchesCurrent
    val isDownloaded = downloadMatchesCurrent && audioDownloadState.isComplete

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            0.9.dp,
            if (isCurrentSurah || hifz.enabled) noorColors.goldPrimary.copy(alpha = 0.65f) else noorColors.glassBorder
        ),
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("advanced_audio_player_dock")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = noorColors.goldPrimary,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onPlayOrToggleAyah(currentAyahNum) }
                        .testTag("player_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) strings.pauseLabel else strings.playLabel,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isExpanded = !isExpanded }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioHarmonicVisualizer(
                            isPlaying = isPlaying,
                            speed = playbackSpeed,
                            modifier = Modifier.size(width = 22.dp, height = 16.dp)
                        )
                        Text(
                            text = if (isCurrentSurah) {
                                "${strings.ayahWord} $currentAyahNum / ${surah.ayahCount}"
                            } else {
                                surah.nameArabic
                            },
                            style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                            color = noorColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (hifz.enabled) {
                            LuminousPillBadge(text = "${hifz.currentRepeatIndex}/${hifz.repeatPerAyah}")
                        }
                    }
                    Text(
                        text = if (isCurrentSurah && !recitationState.statusMessage.isNullOrBlank()) {
                            recitationState.statusMessage
                        } else {
                            "${activeReciter.nameArabic} • ${formatQuranSpeedLabel(playbackSpeed)}"
                        },
                        style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                        color = if (isCurrentSurah && recitationState.status == AudioPlaybackStatus.ERROR) {
                            MaterialTheme.colorScheme.error
                        } else {
                            noorColors.textSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onPlayPreviousAyah,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_previous_ayah")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = strings.prevSurahLabel,
                        tint = noorColors.textPrimary
                    )
                }

                IconButton(
                    onClick = onPlayNextAyah,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_next_ayah")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = strings.nextSurahLabel,
                        tint = noorColors.textPrimary
                    )
                }

                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_expand_toggle")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = noorColors.goldPrimary
                    )
                }
            }

            if (isCurrentSurah && !isExpanded) {
                LinearProgressIndicator(
                    progress = { recitationState.progressFraction.coerceIn(0f, 1f) },
                    color = noorColors.goldPrimary,
                    trackColor = noorColors.subtleDivider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(CircleShape)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isCurrentSurah) {
                        Column {
                            Slider(
                                value = recitationState.progressFraction.coerceIn(0f, 1f),
                                onValueChange = onSeek,
                                colors = SliderDefaults.colors(
                                    thumbColor = noorColors.goldPrimary,
                                    activeTrackColor = noorColors.goldPrimary,
                                    inactiveTrackColor = noorColors.subtleDivider
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .testTag("player_seek_slider")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatDurationMmSs(recitationState.positionMs),
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                    color = noorColors.textSecondary
                                )
                                Text(
                                    text = formatDurationMmSs(recitationState.durationMs),
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                    color = noorColors.textSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (showSpeedStrip) noorColors.goldPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showSpeedStrip = !showSpeedStrip
                                    if (showSpeedStrip) showHifzStrip = false
                                }
                                .testTag("player_speed_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = noorColors.goldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = formatQuranSpeedLabel(playbackSpeed),
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                    color = noorColors.goldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hifz.enabled || showHifzStrip) {
                                noorColors.goldPrimary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showHifzStrip = !showHifzStrip
                                    if (showHifzStrip) showSpeedStrip = false
                                }
                                .testTag("player_hifz_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = if (hifz.enabled || showHifzStrip) noorColors.goldPrimary else noorColors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                val hifzLabel = when {
                                    hifz.enabled -> "${hifz.currentRepeatIndex}/${hifz.repeatPerAyah}"
                                    strings.language == AppLanguage.AR -> "حلقة الحفظ"
                                    else -> "Hifz Loop"
                                }
                                Text(
                                    text = hifzLabel,
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                    color = if (hifz.enabled || showHifzStrip) noorColors.goldPrimary else noorColors.textSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenReciterPicker,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_reciter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = strings.quranFilterRecitations,
                                tint = noorColors.goldPrimary
                            )
                        }

                        IconButton(
                            onClick = onCycleRepeatMode,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_repeat_button")
                        ) {
                            val repeatIcon = if (recitationState.repeatMode == RecitationRepeatMode.REPEAT_AYAH) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            }
                            val repeatTint = if (recitationState.repeatMode == RecitationRepeatMode.NONE) {
                                noorColors.textSecondary
                            } else {
                                noorColors.goldPrimary
                            }
                            Icon(
                                imageVector = repeatIcon,
                                contentDescription = recitationState.repeatMode.labelArabic,
                                tint = repeatTint
                            )
                        }

                        IconButton(
                            onClick = onStop,
                            enabled = isCurrentSurah,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = strings.pauseLabel,
                                tint = if (isCurrentSurah) noorColors.textPrimary else noorColors.textSecondary.copy(alpha = 0.4f)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showSpeedStrip) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            items(QuranPlaybackSpeedOptions) { preset ->
                                val isSelected = abs(playbackSpeed - preset) < 0.05f
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSetSpeed(preset) },
                                    label = {
                                        Text(
                                            text = formatQuranSpeedLabel(preset),
                                            style = MaterialTheme.typography.labelMedium.tabularNumerals()
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                        selectedLabelColor = noorColors.goldPrimary
                                    ),
                                    modifier = Modifier.testTag("speed_preset_$preset")
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showHifzStrip) {
                        val safeStart = hifz.startAyah.coerceIn(1, surah.ayahCount)
                        val safeEnd = hifz.endAyah.coerceIn(safeStart, surah.ayahCount)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = hifz.enabled,
                                    onClick = {
                                        onUpdateHifzLoop(!hifz.enabled, safeStart, safeEnd, hifz.repeatPerAyah)
                                    },
                                    label = {
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) {
                                                if (hifz.enabled) "تكرار الحفظ مفعّل" else "تفعيل حلقة الحفظ"
                                            } else {
                                                if (hifz.enabled) "Loop Active" else "Enable Loop"
                                            },
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                        selectedLabelColor = noorColors.goldPrimary
                                    ),
                                    modifier = Modifier.testTag("hifz_enable_chip")
                                )

                                FilterChip(
                                    selected = hideWordsForHifzTest,
                                    onClick = onToggleHideWordsForHifzTest,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (hideWordsForHifzTest) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) {
                                                if (hideWordsForHifzTest) "إظهار الآيات" else "اختبار الحفظ"
                                            } else {
                                                if (hideWordsForHifzTest) "Show Verses" else "Hifz Quiz"
                                            },
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                        selectedLabelColor = noorColors.goldPrimary
                                    ),
                                    modifier = Modifier.testTag("hifz_hide_words_chip")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "$safeStart – $safeEnd",
                                        style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                        color = noorColors.textSecondary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val nextEnd = if (safeEnd < surah.ayahCount) safeEnd + 1 else safeStart
                                                onUpdateHifzLoop(hifz.enabled, safeStart, nextEnd, hifz.repeatPerAyah)
                                            }
                                            .testTag("hifz_expand_range")
                                    ) {
                                        Text(
                                            text = "+1",
                                            style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                            color = noorColors.goldPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(1, 3, 5, 10).forEach { reps ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (hifz.repeatPerAyah == reps) {
                                                noorColors.goldPrimary.copy(alpha = 0.2f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onUpdateHifzLoop(true, safeStart, safeEnd, reps)
                                                }
                                                .testTag("hifz_repeat_$reps")
                                        ) {
                                            Text(
                                                text = "${reps}×",
                                                style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                                color = if (hifz.repeatPerAyah == reps) noorColors.goldPrimary else noorColors.textSecondary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = noorColors.subtleDivider)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDownloaded) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = noorColors.goldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = if (strings.language == AppLanguage.AR) "حفظ التلاوة دون إنترنت" else "Offline Audio",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = noorColors.textPrimary
                                    )
                                    Text(
                                        text = if (isDownloadingAnotherSurah) {
                                            if (strings.language == AppLanguage.AR) "هناك تنزيل آخر قيد التنفيذ" else "Another download in progress"
                                        } else {
                                            "$downloadedAyahs / ${surah.ayahCount}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                        color = noorColors.textSecondary
                                    )
                                }
                            }
                            TextButton(
                                onClick = when {
                                    isDownloadingThisSurah || isDownloadingAnotherSurah -> onCancelSurahAudioDownload
                                    isDownloaded -> onDeleteSurahAudio
                                    else -> onDownloadSurahAudio
                                },
                                modifier = Modifier.testTag("surah_offline_download_button")
                            ) {
                                Text(
                                    text = when {
                                        isDownloadingThisSurah || isDownloadingAnotherSurah -> strings.cancel
                                        isDownloaded -> if (strings.language == AppLanguage.AR) "حذف" else "Delete"
                                        downloadedAyahs > 0 -> if (strings.language == AppLanguage.AR) "استكمال" else "Resume"
                                        else -> if (strings.language == AppLanguage.AR) "تنزيل" else "Download"
                                    },
                                    color = noorColors.goldPrimary
                                )
                            }
                        }

                        if (isDownloadingThisSurah || downloadedAyahs > 0) {
                            LinearProgressIndicator(
                                progress = {
                                    if (isDownloadingThisSurah || downloadMatchesCurrent) {
                                        audioDownloadState.progressFraction
                                    } else {
                                        0f
                                    }
                                },
                                color = noorColors.goldPrimary,
                                trackColor = noorColors.subtleDivider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                            )
                        }
                        if (downloadMatchesCurrent && !audioDownloadState.errorMessage.isNullOrBlank()) {
                            Text(
                                text = audioDownloadState.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioHarmonicVisualizer(
    isPlaying: Boolean,
    speed: Float,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val phase = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "quran_audio_wave")
        val animatedPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween((1200 / speed.coerceIn(0.5f, 2.0f)).toInt(), easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        animatedPhase
    } else {
        0f
    }
    val gold = noorColors.goldPrimary
    val muted = noorColors.textSecondary.copy(alpha = 0.55f)

    Canvas(modifier = modifier) {
        val barCount = 5
        val spacing = size.width / (barCount * 2f - 1f)
        val barWidth = spacing.coerceAtLeast(2.dp.toPx())
        for (i in 0 until barCount) {
            val factor = if (isPlaying) {
                0.28f + 0.72f * ((sin(phase + i * 1.15f) + 1f) * 0.5f)
            } else {
                0.22f + (i % 2) * 0.14f
            }
            val barH = size.height * factor
            val x = i * (barWidth + spacing * 0.85f)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = if (i % 2 == 0) gold else muted,
                topLeft = Offset(x, y),
                size = Size(barWidth.coerceAtMost(3.5.dp.toPx()), barH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}
