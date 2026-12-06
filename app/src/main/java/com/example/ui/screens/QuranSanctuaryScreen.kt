package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedQuranData
import com.example.domain.engine.AmbientSoundState
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.Ayah
import com.example.domain.model.RecitationState
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.QuranIndexMiniMediaPlayer
import com.example.ui.components.QuranInteractiveMediaPlayerDock
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.ThemeModeToggleChip
import com.example.ui.components.formatQuranSpeedLabel
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.quranVerseTextStyle

@Composable
fun QuranSanctuaryScreen(
    selectedSurahId: Int?,
    surahs: List<Surah>,
    isQuranLoading: Boolean,
    quranLoadError: String?,
    isTafsirLoading: Boolean,
    tafsirLoadError: String?,
    onRetryTafsir: () -> Unit,
    searchQuery: String,
    lastReadSurahId: Int,
    lastReadAyahNumber: Int,
    quranFontSizeSp: Float,
    selectedReciterId: String,
    favoriteReciterIds: Set<String>,
    playbackSpeed: Float,
    recitationState: RecitationState,
    quranAudioDownloadState: QuranAudioDownloadState,
    lightingMode: NoorLightingMode,
    ambientSoundState: AmbientSoundState,
    onCycleLightingMode: () -> Unit,
    onToggleAmbientMute: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onCloseSurah: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onToggleFavoriteReciter: (String) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onPlayNextAyah: (Surah) -> Unit,
    onPlayPreviousAyah: (Surah) -> Unit,
    onSeekRecitation: (Float) -> Unit,
    onPlayOrToggleAyah: (Surah, Int) -> Unit,
    onStopRecitation: () -> Unit,
    onRefreshQuranAudioDownload: (Surah, Reciter) -> Unit,
    onDownloadQuranSurahAudio: (Surah, Reciter) -> Unit,
    onCancelQuranSurahAudioDownload: (Surah, Reciter) -> Unit,
    onDeleteQuranSurahAudio: (Surah, Reciter) -> Unit
) {
    if (surahs.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isQuranLoading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text("جارٍ تجهيز المصحف الشريف...")
                } else {
                    Text(
                        text = quranLoadError ?: "بيانات المصحف غير متاحة حالياً",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        return
    }

    val activeSurah = remember(selectedSurahId, surahs) {
        selectedSurahId?.let { id -> surahs.firstOrNull { it.id == id } }
    }
    val activeReciter = remember(selectedReciterId) {
        CuratedQuranData.reciters.firstOrNull { it.id == selectedReciterId }
            ?: CuratedQuranData.reciters.first()
    }
    var showReciterSheet by remember { mutableStateOf(false) }

    if (activeSurah != null) {
        LaunchedEffect(activeSurah.id, activeReciter.id) {
            onRefreshQuranAudioDownload(activeSurah, activeReciter)
        }
        BackHandler { onCloseSurah() }
        SurahReaderView(
            surah = activeSurah,
            activeReciter = activeReciter,
            quranFontSizeSp = quranFontSizeSp,
            favoriteReciterIds = favoriteReciterIds,
            playbackSpeed = playbackSpeed,
            recitationState = recitationState,
            quranAudioDownloadState = quranAudioDownloadState,
            isTafsirLoading = isTafsirLoading,
            tafsirLoadError = tafsirLoadError,
            onRetryTafsir = onRetryTafsir,
            lightingMode = lightingMode,
            ambientSoundState = ambientSoundState,
            onCycleLightingMode = onCycleLightingMode,
            onToggleAmbientMute = onToggleAmbientMute,
            onBack = onCloseSurah,
            onAdjustFontSize = onAdjustFontSize,
            onSelectReciter = onSelectReciter,
            onOpenReciterPicker = { showReciterSheet = true },
            onSetPlaybackSpeed = onSetPlaybackSpeed,
            onCycleRepeatMode = onCycleRepeatMode,
            onPlayNextAyah = { onPlayNextAyah(activeSurah) },
            onPlayPreviousAyah = { onPlayPreviousAyah(activeSurah) },
            onSeekRecitation = onSeekRecitation,
            onPlayOrToggleAyah = onPlayOrToggleAyah,
            onStopRecitation = onStopRecitation,
            onDownloadSurahAudio = { onDownloadQuranSurahAudio(activeSurah, activeReciter) },
            onCancelSurahAudioDownload = { onCancelQuranSurahAudioDownload(activeSurah, activeReciter) },
            onDeleteSurahAudio = { onDeleteQuranSurahAudio(activeSurah, activeReciter) }
        )
    } else {
        SurahIndexView(
            surahs = surahs,
            searchQuery = searchQuery,
            lastReadSurahId = lastReadSurahId,
            lastReadAyahNumber = lastReadAyahNumber,
            activeReciter = activeReciter,
            playbackSpeed = playbackSpeed,
            recitationState = recitationState,
            ambientSoundState = ambientSoundState,
            onToggleAmbientMute = onToggleAmbientMute,
            onSearchChange = onSearchChange,
            onOpenSurah = onOpenSurah,
            onPlayOrToggleAyah = onPlayOrToggleAyah,
            onStopRecitation = onStopRecitation,
            onSetPlaybackSpeed = onSetPlaybackSpeed,
            onOpenReciterPicker = { showReciterSheet = true }
        )
    }

    if (showReciterSheet) {
        ReciterSelectionSheet(
            activeReciterId = activeReciter.id,
            favoriteReciterIds = favoriteReciterIds,
            onSelectReciter = { reciter ->
                onSelectReciter(reciter)
                showReciterSheet = false
            },
            onToggleFavoriteReciter = onToggleFavoriteReciter,
            onDismiss = { showReciterSheet = false }
        )
    }
}

@Composable
private fun SurahIndexView(
    surahs: List<Surah>,
    searchQuery: String,
    lastReadSurahId: Int,
    lastReadAyahNumber: Int,
    activeReciter: Reciter,
    playbackSpeed: Float,
    recitationState: RecitationState,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onPlayOrToggleAyah: (Surah, Int) -> Unit,
    onStopRecitation: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onOpenReciterPicker: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    val filteredSurahs = remember(searchQuery, surahs) {
        if (searchQuery.isBlank()) surahs
        else {
            val query = searchQuery.trim()
            surahs.filter { surah ->
                surah.nameArabic.contains(query) ||
                    surah.subtitleArabic.contains(query) ||
                    surah.ayahs.any { ayah -> ayah.arabicText.contains(query) }
            }
        }
    }
    val lastSurah = remember(lastReadSurahId, surahs) {
        surahs.firstOrNull { it.id == lastReadSurahId } ?: surahs.first()
    }
    val playerSurah = remember(recitationState.surahId, recitationState.status, lastSurah, surahs) {
        if (recitationState.status != AudioPlaybackStatus.IDLE) {
            surahs.firstOrNull { it.id == recitationState.surahId } ?: lastSurah
        } else {
            lastSurah
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = QuranLazyItemKeys.indexHeader) {
                ArabicSectionHeader(
                    title = "المُصْحَفُ وَالتَّدَبُّر",
                    subtitle = "المصحف الشريف كاملاً، تلاوة خاشعة، وحفظ موضع القراءة",
                    trailing = {
                        AmbientSoundControlPill(
                            soundState = ambientSoundState,
                            onToggleMute = onToggleAmbientMute,
                            compact = true
                        )
                    }
                )
            }

            item(key = QuranLazyItemKeys.indexSource) {
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://tanzil.net"))
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "مصدر النص العثماني: مشروع تنزيل (Tanzil) — الإصدار 1.1",
                        textAlign = TextAlign.Center
                    )
                }
            }

            item(key = QuranLazyItemKeys.indexPlayer) {
                val targetAyah = when {
                    recitationState.status != AudioPlaybackStatus.IDLE &&
                        recitationState.surahId == playerSurah.id -> recitationState.ayahNumber
                    playerSurah.id == lastReadSurahId -> lastReadAyahNumber
                    else -> 1
                }
                QuranIndexMiniMediaPlayer(
                    activeSurah = playerSurah,
                    activeReciter = activeReciter,
                    recitationState = recitationState,
                    playbackSpeed = playbackSpeed,
                    onPlayOrToggle = { onPlayOrToggleAyah(playerSurah, targetAyah) },
                    onStop = onStopRecitation,
                    onSetSpeed = onSetPlaybackSpeed,
                    onOpenReciterPicker = onOpenReciterPicker,
                    onOpenSurah = { onOpenSurah(playerSurah.id) }
                )
            }

            item(key = QuranLazyItemKeys.indexResume) {
                SanctuaryCard(
                    highlighted = true,
                    onClick = { onOpenSurah(lastSurah.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_last_surah_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LuminousPillBadge(
                                text = "متابعة التلاوة الأخيرة",
                                icon = Icons.Rounded.Bookmark
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = lastSurah.nameArabic,
                                style = MaterialTheme.typography.headlineLarge,
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = "توقفت عند الآية $lastReadAyahNumber • ${lastSurah.subtitleArabic}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = "فتح السورة",
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            item(key = QuranLazyItemKeys.indexSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_search_field"),
                    placeholder = {
                        Text("ابحث باسم السورة أو نص الآية...", style = MaterialTheme.typography.bodyMedium)
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = "بحث")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = noorColors.goldPrimary,
                        unfocusedBorderColor = noorColors.glassBorder,
                        focusedContainerColor = noorColors.glassSurface,
                        unfocusedContainerColor = noorColors.glassSurface
                    )
                )
            }

            items(filteredSurahs, key = { QuranLazyItemKeys.surah(it.id) }) { surah ->
                SanctuaryCard(
                    onClick = { onOpenSurah(surah.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_card_${surah.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SurahNumberMedallion(number = surah.id)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surah.nameArabic,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.textPrimary
                            )
                            Text(
                                text = surah.subtitleArabic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            LuminousPillBadge(text = surah.revelationTypeArabic)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${surah.ayahCount} آيات",
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }
            }

            item(key = QuranLazyItemKeys.indexBottomSpacer) { Spacer(modifier = Modifier.height(104.dp)) }
        }
    }
}

@Composable
private fun SurahNumberMedallion(number: Int) {
    val noorColors = LocalNoorColors.current
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension * 0.66f
            val tl = Offset((size.width - s) / 2f, (size.height - s) / 2f)
            rotate(0f, pivot = center) {
                drawRect(
                    color = noorColors.goldPrimary.copy(alpha = 0.55f),
                    topLeft = tl,
                    size = Size(s, s),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            rotate(45f, pivot = center) {
                drawRect(
                    color = noorColors.goldPrimary.copy(alpha = 0.55f),
                    topLeft = tl,
                    size = Size(s, s),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = noorColors.goldPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahReaderView(
    surah: Surah,
    activeReciter: Reciter,
    quranFontSizeSp: Float,
    favoriteReciterIds: Set<String>,
    playbackSpeed: Float,
    recitationState: RecitationState,
    quranAudioDownloadState: QuranAudioDownloadState,
    isTafsirLoading: Boolean,
    tafsirLoadError: String?,
    onRetryTafsir: () -> Unit,
    lightingMode: NoorLightingMode,
    ambientSoundState: AmbientSoundState,
    onCycleLightingMode: () -> Unit,
    onToggleAmbientMute: () -> Unit,
    onBack: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onOpenReciterPicker: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onPlayNextAyah: () -> Unit,
    onPlayPreviousAyah: () -> Unit,
    onSeekRecitation: (Float) -> Unit,
    onPlayOrToggleAyah: (Surah, Int) -> Unit,
    onStopRecitation: () -> Unit,
    onDownloadSurahAudio: () -> Unit,
    onCancelSurahAudioDownload: () -> Unit,
    onDeleteSurahAudio: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    var selectedTafsirAyahNumber by remember(surah.id) { mutableStateOf<Int?>(null) }
    val tafsirAyah = selectedTafsirAyahNumber?.let { number ->
        surah.ayahs.firstOrNull { it.numberInSurah == number }
    }

    val listState = rememberLazyListState()

    val favoriteReciters = remember(favoriteReciterIds) {
        CuratedQuranData.reciters.filter { favoriteReciterIds.contains(it.id) }
    }

    // Smooth auto-scroll to active Ayah whenever recitation advances or navigates
    LaunchedEffect(recitationState.surahId, recitationState.ayahNumber, recitationState.status) {
        if (recitationState.surahId == surah.id && recitationState.status != AudioPlaybackStatus.IDLE) {
            val headerOffset = if (surah.hasBismillah) 2 else 1
            val targetIdx = (headerOffset + recitationState.ayahNumber - 1).coerceIn(0, surah.ayahs.size + headerOffset)
            listState.animateScrollToItem(index = targetIdx)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Reader Top Bar
            Surface(
                color = noorColors.glassSurface,
                border = BorderStroke(0.75.dp, noorColors.glassBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("surah_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "العودة لقائمة السور",
                                tint = noorColors.textPrimary
                            )
                        }
                        Column {
                            Text(
                                text = surah.nameArabic,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.goldPrimary
                            )
                            Text(
                                text = "${surah.revelationTypeArabic} • ${surah.ayahCount} آيات",
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.textSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AmbientSoundControlPill(
                            soundState = ambientSoundState,
                            onToggleMute = onToggleAmbientMute,
                            compact = true
                        )
                        IconButton(
                            onClick = { onAdjustFontSize(-2f) },
                            modifier = Modifier.testTag("quran_font_decrease")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "تصغير الخط", tint = noorColors.textPrimary)
                        }
                        IconButton(
                            onClick = { onAdjustFontSize(2f) },
                            modifier = Modifier.testTag("quran_font_increase")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "تكبير الخط", tint = noorColors.textPrimary)
                        }
                        IconButton(
                            onClick = onOpenReciterPicker,
                            modifier = Modifier.testTag("reciter_picker_button")
                        ) {
                            Icon(
                                Icons.Rounded.RecordVoiceOver,
                                contentDescription = "اختيار القارئ والمفضلة",
                                tint = noorColors.goldPrimary
                            )
                        }
                    }
                }

                // Inline Reading Mood Strip directly on the canvas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "حجم الخط: ${quranFontSizeSp.toInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.textSecondary
                    )
                    ThemeModeToggleChip(
                        lightingMode = lightingMode,
                        onCycleMode = onCycleLightingMode
                    )
                }
            }

            // Verses List with Audio Quick Strip
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("quran_ayah_list"),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick Audio Launch & Favorite Reciters Bar
                item(key = QuranLazyItemKeys.readerAudioControls) {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "المشغل الصوتي • ${activeReciter.nameArabic}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = noorColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "السرعة ${formatQuranSpeedLabel(playbackSpeed)} • ${activeReciter.sourceAttributionArabic}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = noorColors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val targetAyah = if (recitationState.surahId == surah.id &&
                                        recitationState.status != AudioPlaybackStatus.IDLE
                                    ) {
                                        recitationState.ayahNumber
                                    } else {
                                        1
                                    }
                                    onPlayOrToggleAyah(surah, targetAyah)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = noorColors.goldPrimary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("play_full_surah_button")
                            ) {
                                val isPlayingSurah = recitationState.surahId == surah.id &&
                                    recitationState.status == AudioPlaybackStatus.PLAYING
                                Icon(
                                    imageVector = if (isPlayingSurah) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isPlayingSurah) "إيقاف" else "تلاوة السورة",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (favoriteReciters.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(favoriteReciters, key = { QuranLazyItemKeys.favoriteReciter(it.id) }) { fav ->
                                    val selected = fav.id == activeReciter.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectReciter(fav) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = noorColors.goldPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = fav.nameArabic.removePrefix("الشيخ "),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                            selectedLabelColor = noorColors.goldPrimary
                                        ),
                                        modifier = Modifier.testTag("fav_reciter_chip_${fav.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                if (surah.ayahs.isEmpty()) {
                    item(key = QuranLazyItemKeys.readerEmptyAyahMessage) {
                        Text(
                            text = "تعذر عرض آيات هذه السورة حالياً. أغلق المصحف ثم افتحه مجدداً.",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_empty_ayahs"),
                            textAlign = TextAlign.Center,
                            color = noorColors.textSecondary,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                if (surah.hasBismillah) {
                    item(key = QuranLazyItemKeys.readerBismillah) {
                        SanctuaryCard(
                            modifier = Modifier.fillMaxWidth(),
                            highlighted = true
                        ) {
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                style = quranVerseTextStyle(quranFontSizeSp + 2f),
                                color = noorColors.goldPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                items(surah.ayahs, key = { QuranLazyItemKeys.ayah(surah.id, it.numberInSurah) }) { ayah ->
                    val isPlayingThis = recitationState.surahId == surah.id &&
                        recitationState.ayahNumber == ayah.numberInSurah &&
                        recitationState.status != AudioPlaybackStatus.IDLE

                    SanctuaryCard(
                        highlighted = isPlayingThis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ayah_card_${surah.id}_${ayah.numberInSurah}")
                    ) {
                        val textColor by animateColorAsState(
                            targetValue = if (isPlayingThis) noorColors.goldSoft else noorColors.textPrimary,
                            animationSpec = tween(250),
                            label = "ayah_highlight_color"
                        )
                        Text(
                            text = "${ayah.arabicText} ﴿${ayah.numberInSurah}﴾",
                            style = quranVerseTextStyle(quranFontSizeSp),
                            color = textColor,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quran_ayah_text_${surah.id}_${ayah.numberInSurah}")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { selectedTafsirAyahNumber = ayah.numberInSurah },
                                modifier = Modifier.testTag("tafsir_button_${ayah.numberInSurah}")
                            ) {
                                Text(
                                    text = when {
                                        !ayah.tafsirText.isNullOrBlank() -> "التفسير الميسر"
                                        isTafsirLoading -> "جارٍ تحميل التفسير"
                                        else -> "عرض التفسير"
                                    },
                                    color = noorColors.emeraldAccent,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isPlayingThis) noorColors.goldPrimary else noorColors.goldPrimary.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onPlayOrToggleAyah(surah, ayah.numberInSurah) }
                                    .testTag("play_ayah_${ayah.numberInSurah}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val icon = if (isPlayingThis && recitationState.status == AudioPlaybackStatus.PLAYING) {
                                        Icons.Rounded.Pause
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = "تلاوة الآية",
                                        tint = if (isPlayingThis) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isPlayingThis && recitationState.status == AudioPlaybackStatus.PLAYING) "إيقاف" else "تلاوة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isPlayingThis) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = QuranLazyItemKeys.readerBottomSpacer) { Spacer(modifier = Modifier.height(16.dp)) }
            }

            // Always-visible Interactive Media Player Dock (positioned cleanly above floating portal orb)
            QuranInteractiveMediaPlayerDock(
                surah = surah,
                activeReciter = activeReciter,
                recitationState = recitationState,
                playbackSpeed = playbackSpeed,
                onPlayOrToggleAyah = { ayahNum -> onPlayOrToggleAyah(surah, ayahNum) },
                onPlayNextAyah = onPlayNextAyah,
                onPlayPreviousAyah = onPlayPreviousAyah,
                onSeek = onSeekRecitation,
                onSetSpeed = onSetPlaybackSpeed,
                onCycleRepeatMode = onCycleRepeatMode,
                onStop = onStopRecitation,
                onOpenReciterPicker = onOpenReciterPicker,
                audioDownloadState = quranAudioDownloadState,
                onDownloadSurahAudio = onDownloadSurahAudio,
                onCancelSurahAudioDownload = onCancelSurahAudioDownload,
                onDeleteSurahAudio = onDeleteSurahAudio,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 92.dp)
            )
        }
    }

    // Verified Tafsir Bottom Sheet
    if (tafsirAyah != null) {
        val ayah = tafsirAyah
        ModalBottomSheet(
            onDismissRequest = { selectedTafsirAyahNumber = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                LuminousPillBadge(text = "${surah.nameArabic} • الآية ${ayah.numberInSurah}")
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = ayah.arabicText,
                    style = quranVerseTextStyle(22f),
                    color = noorColors.goldPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (!ayah.tafsirText.isNullOrBlank()) {
                    Text(
                        text = ayah.tafsirText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = noorColors.textPrimary
                    )
                } else if (isTafsirLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text("جارٍ تحميل التفسير الميسر من المصدر الرسمي...")
                    }
                } else {
                    Text(
                        text = tafsirLoadError
                            ?: "لم يتم تحميل تفسير هذه السورة بعد. يلزم الاتصال بالإنترنت للتنزيل الأول.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRetryTafsir,
                        enabled = !isTafsirLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إعادة تحميل التفسير")
                    }
                }

                ayah.tafsirFootnotes?.takeIf { it.isNotBlank() }?.let { footnotes ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "الحواشي: $footnotes",
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }

                ayah.tafsirSource?.takeIf { it.isNotBlank() }?.let { source ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "المصدر: $source",
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.emeraldAccent
                    )
                }

                if (!ayah.tafsirText.isNullOrBlank() && !tafsirLoadError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tafsirLoadError,
                        style = MaterialTheme.typography.labelSmall,
                        color = noorColors.textSecondary
                    )
                }

                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://quranenc.com/ar/browse/arabic_moyassar")
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("عرض المصدر الرسمي وشروط إعادة النشر — QuranEnc.com")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReciterSelectionSheet(
    activeReciterId: String,
    favoriteReciterIds: Set<String>,
    onSelectReciter: (Reciter) -> Unit,
    onToggleFavoriteReciter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val sortedReciters = remember(favoriteReciterIds) {
        CuratedQuranData.reciters.sortedByDescending { favoriteReciterIds.contains(it.id) }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "اختيار القارئ والمفضلة",
                style = MaterialTheme.typography.headlineMedium,
                color = noorColors.textPrimary
            )
            Text(
                text = "اضغط على النجمة لحفظ قرائك المفضلين للوصول السريع، مع بث خارجي مباشر لتلاوات القراء.",
                style = MaterialTheme.typography.bodyMedium,
                color = noorColors.textSecondary
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(sortedReciters, key = { QuranLazyItemKeys.reciter(it.id) }) { reciter ->
                    val isSelected = reciter.id == activeReciterId
                    val isFavorite = favoriteReciterIds.contains(reciter.id)
                    SanctuaryCard(
                        highlighted = isSelected,
                        onClick = { onSelectReciter(reciter) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reciter_card_${reciter.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = reciter.nameArabic,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = noorColors.textPrimary
                                    )
                                    if (isSelected) {
                                        LuminousPillBadge(text = "المختار")
                                    }
                                }
                                Text(
                                    text = "${reciter.styleArabic} • ${reciter.sourceAttributionArabic}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = noorColors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onToggleFavoriteReciter(reciter.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_fav_reciter_${reciter.id}")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                    tint = if (isFavorite) noorColors.goldPrimary else noorColors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
