package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.domain.model.RecitationRepeatMode
import com.example.domain.model.RecitationState
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.theme.LocalNoorColors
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

/**
 * Compact live media banner shown on the Quran Surah index so users can immediately play,
 * pause, stop, or adjust speed of recitation without leaving the index.
 */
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
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل التلاوة",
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
                        "${activeSurah.nameArabic} • آية ${recitationState.ayahNumber}"
                    } else {
                        "مشغّل التلاوة • ${activeSurah.nameArabic}"
                    },
                    style = MaterialTheme.typography.titleMedium,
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

            // Inline speed toggle chip
            Surface(
                shape = CircleShape,
                color = if (showSpeedRow) noorColors.goldPrimary.copy(alpha = 0.2f) else noorColors.subtleDivider,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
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
                        contentDescription = "سرعة التلاوة",
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatQuranSpeedLabel(playbackSpeed),
                        style = MaterialTheme.typography.labelMedium,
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
                    contentDescription = "اختيار القارئ",
                    tint = noorColors.emeraldAccent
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
                        contentDescription = "إيقاف التلاوة",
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
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = noorColors.goldPrimary
                        )
                    )
                }
            }
        }
    }
}

/**
 * Full interactive Quran media player dock hosted directly inside the Surah Reader view
 * with animated waveform visualizer, Play/Pause/Stop transport, ayah navigation, seek bar,
 * speed presets (0.5x..2.0x), and external CDN reciter switcher.
 */
@Composable
fun QuranInteractiveMediaPlayerDock(
    surah: Surah,
    activeReciter: Reciter,
    recitationState: RecitationState,
    playbackSpeed: Float,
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
    var showSpeedStrip by remember { mutableStateOf(false) }

    val isCurrentSurah = recitationState.surahId == surah.id &&
        recitationState.status != AudioPlaybackStatus.IDLE
    val currentAyahNum = if (isCurrentSurah) recitationState.ayahNumber else 1
    val isPlaying = isCurrentSurah && recitationState.status == AudioPlaybackStatus.PLAYING
    val isLoading = isCurrentSurah && recitationState.status == AudioPlaybackStatus.LOADING

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.99f),
        border = BorderStroke(
            1.2.dp,
            if (isCurrentSurah) noorColors.goldPrimary.copy(alpha = 0.65f) else noorColors.glassBorder
        ),
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("advanced_audio_player_dock")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: Waveform + Status + Reciter Quick Button + Ayah Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AudioHarmonicVisualizer(
                        isPlaying = isPlaying,
                        speed = playbackSpeed,
                        modifier = Modifier.size(width = 28.dp, height = 22.dp)
                    )
                    Column {
                        Text(
                            text = if (isCurrentSurah) {
                                recitationState.statusMessage ?: recitationState.status.labelArabic
                            } else {
                                "مشغّل التلاوة • ${surah.nameArabic}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeReciter.nameArabic} • مصدر خارجي مباشر",
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.emeraldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onOpenReciterPicker)
                        )
                    }
                }

                LuminousPillBadge(text = "$currentAyahNum/${surah.ayahCount}")
            }

            // Seek Slider + Live Timestamps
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
                            .height(22.dp)
                            .testTag("player_seek_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMmSs(recitationState.positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.textSecondary
                        )
                        Text(
                            text = formatDurationMmSs(recitationState.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.textSecondary
                        )
                    }
                }
            }

            // Expandable Playback Speed Presets
            AnimatedVisibility(visible = showSpeedStrip) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(QuranPlaybackSpeedOptions) { preset ->
                        val isSelected = abs(playbackSpeed - preset) < 0.05f
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSetSpeed(preset) },
                            label = {
                                Text(
                                    text = formatQuranSpeedLabel(preset),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.22f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("speed_preset_$preset")
                        )
                    }
                }
            }

            // Transport & Contextual Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (showSpeedStrip) noorColors.goldPrimary.copy(alpha = 0.2f) else noorColors.subtleDivider,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { showSpeedStrip = !showSpeedStrip }
                        .testTag("player_speed_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "سرعة التلاوة",
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formatQuranSpeedLabel(playbackSpeed),
                            style = MaterialTheme.typography.labelMedium,
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onPlayPreviousAyah,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_previous_ayah")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "الآية السابقة",
                            tint = noorColors.textPrimary
                        )
                    }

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
                                    contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل التلاوة",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onPlayNextAyah,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_next_ayah")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "الآية التالية",
                            tint = noorColors.textPrimary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            noorColors.emeraldAccent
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
                            contentDescription = "إيقاف التلاوة",
                            tint = if (isCurrentSurah) noorColors.textPrimary else noorColors.textSecondary.copy(alpha = 0.4f)
                        )
                    }
                }

                val downloadMatchesCurrent = audioDownloadState.surahId == surah.id &&
                    audioDownloadState.reciterId == activeReciter.id
                val downloadedAyahs = if (downloadMatchesCurrent) {
                    audioDownloadState.downloadedAyahs
                } else {
                    0
                }
                val isDownloadingThisSurah = downloadMatchesCurrent &&
                    audioDownloadState.isDownloading
                val isDownloadingAnotherSurah = audioDownloadState.isDownloading &&
                    !downloadMatchesCurrent
                val isDownloaded = downloadMatchesCurrent && audioDownloadState.isComplete

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "حفظ التلاوة دون إنترنت",
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = if (isDownloadingAnotherSurah) {
                                    "هناك تنزيل آخر قيد التنفيذ"
                                } else {
                                    "$downloadedAyahs / ${surah.ayahCount} آية محفوظة"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.textSecondary
                            )
                        }
                        TextButton(
                            onClick = when {
                                isDownloadingThisSurah || isDownloadingAnotherSurah ->
                                    onCancelSurahAudioDownload
                                isDownloaded -> onDeleteSurahAudio
                                else -> onDownloadSurahAudio
                            }
                        ) {
                            Text(
                                text = when {
                                    isDownloadingThisSurah || isDownloadingAnotherSurah -> "إلغاء التنزيل"
                                    isDownloaded -> "حذف"
                                    downloadedAyahs > 0 -> "استكمال التنزيل"
                                    else -> "تنزيل السورة"
                                }
                            )
                        }
                    }

                    if (isDownloadingThisSurah || downloadedAyahs > 0) {
                        LinearProgressIndicator(
                            progress = if (isDownloadingThisSurah || downloadMatchesCurrent) {
                                audioDownloadState.progressFraction
                            } else {
                                0f
                            },
                            modifier = Modifier.fillMaxWidth()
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

@Composable
private fun AudioHarmonicVisualizer(
    isPlaying: Boolean,
    speed: Float,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val infinite = rememberInfiniteTransition(label = "quran_audio_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween((1200 / speed.coerceIn(0.5f, 2.0f)).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val gold = noorColors.goldPrimary
    val emerald = noorColors.emeraldAccent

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
                color = if (i % 2 == 0) gold else emerald,
                topLeft = Offset(x, y),
                size = Size(barWidth.coerceAtMost(3.5.dp.toPx()), barH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}
