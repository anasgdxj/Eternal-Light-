package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedQuranData
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.engine.ShareCardPayload
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.Ayah
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.NoorQuietCard
import com.example.ui.components.QuranInteractiveMediaPlayerDock
import com.example.ui.components.ShareCardDesignerSheet
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.quran.AyahCardItem
import com.example.ui.screens.quran.ConnectedMushafChunkCard
import com.example.ui.screens.quran.MushafSelectedAyahBar
import com.example.ui.screens.quran.SurahFooterNavigationRow
import com.example.ui.screens.quran.SurahImmersiveStatusBar
import com.example.ui.screens.quran.SurahReaderTopBar
import com.example.ui.theme.LocalNoorAdaptive
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.quranVerseTextStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SurahReaderView(
    surah: Surah,
    allSurahs: List<Surah>,
    activeReciter: Reciter,
    quranFontSizeSp: Float,
    continuousMushafMode: Boolean,
    quranSepiaMode: Boolean = false,
    bookmarkedAyahKeys: Set<String>,
    favoriteReciterIds: Set<String>,
    playbackSpeed: Float,
    recitationState: RecitationState,
    quranAudioDownloadState: QuranAudioDownloadState,
    isTafsirLoading: Boolean,
    tafsirLoadError: String?,
    requestedAyahScroll: Int?,
    onConsumeRequestedAyahScroll: () -> Unit,
    onRetryTafsir: () -> Unit,
    lightingMode: NoorLightingMode,
    ambientSoundState: AmbientSoundState,
    onCycleLightingMode: () -> Unit,
    onToggleAmbientMute: () -> Unit,
    onToggleReadingMode: () -> Unit,
    onToggleQuranSepia: () -> Unit = {},
    onToggleBookmarkAyah: (Int) -> Unit,
    onRemoveBookmarkedAyah: (surahId: Int, ayahNumber: Int) -> Unit = { targetSurahId, targetAyahNum ->
        if (targetSurahId == surah.id) {
            onToggleBookmarkAyah(targetAyahNum)
        }
    },
    onSaveAyahReflection: (surahName: String, ayahNumber: Int, ayahText: String, note: String) -> Unit,
    onBack: () -> Unit,
    onOpenSurah: (Int, Int?) -> Unit,
    onMarkAyahRead: (Int) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onOpenReciterPicker: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onUpdateHifzLoop: (Boolean, Int, Int, Int, Int) -> Unit,
    onPlayNextAyah: () -> Unit,
    onPlayPreviousAyah: () -> Unit,
    onSeekRecitation: (Float) -> Unit,
    onPlayOrToggleAyah: (Surah, Int) -> Unit,
    onStopRecitation: () -> Unit,
    onDownloadSurahAudio: () -> Unit,
    onCancelSurahAudioDownload: () -> Unit,
    onDeleteSurahAudio: () -> Unit
) {
    val baseNoorColors = LocalNoorColors.current
    val readerNoorColors = remember(quranSepiaMode, baseNoorColors) {
        if (quranSepiaMode) {
            baseNoorColors.copy(
                isSacredNight = false,
                skyTop = Color(0xFFF3E6CE),
                skyHorizon = Color(0xFFE7D3B0),
                goldPrimary = Color(0xFF8C5F13),
                goldSoft = Color(0xFFAB761B),
                emeraldAccent = Color(0xFF8C5F13),
                emeraldSoftContainer = Color(0xFFEBDDC1),
                glassSurface = Color(0xFFF9F1E2),
                glassBorder = Color(0x3D8C5F13),
                quietSurface = Color(0xFFF7EEDB),
                quietBorder = Color(0x2E8C5F13),
                activePillContainer = Color(0xFF8C5F13),
                activePillContent = Color(0xFFFDF8EE),
                haloGlow = Color(0x33C59B38),
                subtleDivider = Color(0x1F332211),
                textPrimary = Color(0xFF281B0F),
                textSecondary = Color(0xFF6B5742)
            )
        } else {
            baseNoorColors
        }
    }

    CompositionLocalProvider(LocalNoorColors provides readerNoorColors) {
        val noorColors = LocalNoorColors.current
        val adaptive = LocalNoorAdaptive.current
        val strings = LocalAppStrings.current
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val listState = rememberLazyListState()

        var showReadingToolsTray by remember { mutableStateOf(false) }
        var immersiveReadingMode by remember { mutableStateOf(false) }
        var showJumpSheet by remember { mutableStateOf(false) }
        var showBookmarksSheet by remember { mutableStateOf(false) }
        var selectedTafsirAyahNumber by remember(surah.id) { mutableStateOf<Int?>(null) }
        var selectedMushafAyahNumber by remember(surah.id) { mutableStateOf<Int?>(null) }
        var hideWordsForHifzTest by remember(surah.id) { mutableStateOf(false) }
        val revealedHifzAyahs = remember(surah.id, hideWordsForHifzTest) { mutableStateMapOf<Int, Boolean>() }
        var sharePayload by remember { mutableStateOf<ShareCardPayload?>(null) }
        var copiedFeedback by remember { mutableStateOf<String?>(null) }
        var feedbackJob by remember { mutableStateOf<Job?>(null) }

        fun showTransientFeedback(message: String, durationMs: Long = 2200L) {
            copiedFeedback = message
            feedbackJob?.cancel()
            feedbackJob = scope.launch {
                delay(durationMs)
                copiedFeedback = null
            }
        }

        LaunchedEffect(listState.isScrollInProgress) {
            if (listState.isScrollInProgress && showReadingToolsTray) {
                showReadingToolsTray = false
            }
        }

        val favoriteReciters = remember(favoriteReciterIds) {
            CuratedQuranData.reciters.filter { favoriteReciterIds.contains(it.id) }
        }
        val mushafChunks = remember(surah.id, surah.ayahs) { surah.ayahs.chunked(12) }
        val chunkTextLayouts = remember(surah.id) { mutableStateMapOf<Int, TextLayoutResult>() }
        val chunkAyahOffsets = remember(surah.id) { mutableStateMapOf<Int, Map<Int, Int>>() }
        val density = LocalDensity.current

        val headerCount = if (surah.hasBismillah) 1 else 0
        val visibleAyahNumber by remember(surah.id, continuousMushafMode, mushafChunks) {
            derivedStateOf {
                val firstIdx = (listState.firstVisibleItemIndex - headerCount).coerceAtLeast(0)
                if (continuousMushafMode) {
                    mushafChunks.getOrNull(firstIdx)?.firstOrNull()?.numberInSurah ?: 1
                } else {
                    (firstIdx + 1).coerceIn(1, surah.ayahCount.coerceAtLeast(1))
                }
            }
        }
        val currentJuz = remember(surah.id, visibleAyahNumber) {
            QuranSearchHelper.lookupJuzForAyah(surah.id, visibleAyahNumber)
        }
        val readingProgressFraction = (visibleAyahNumber.toFloat() / surah.ayahCount.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)

        LaunchedEffect(surah.id, requestedAyahScroll, continuousMushafMode) {
            val target = requestedAyahScroll ?: return@LaunchedEffect
            val clamped = target.coerceIn(1, surah.ayahCount.coerceAtLeast(1))
            val listIndex = if (continuousMushafMode) headerCount + ((clamped - 1) / 12) else headerCount + (clamped - 1)
            listState.scrollToItem(listIndex.coerceAtLeast(0))
            if (continuousMushafMode && clamped > 1) {
                selectedMushafAyahNumber = clamped
            }
            onConsumeRequestedAyahScroll()
        }

        LaunchedEffect(
            recitationState.surahId,
            recitationState.ayahNumber,
            recitationState.status,
            continuousMushafMode,
            chunkTextLayouts.size,
            chunkAyahOffsets.size
        ) {
            if (recitationState.surahId == surah.id && recitationState.status != AudioPlaybackStatus.IDLE) {
                val targetAyah = recitationState.ayahNumber.coerceIn(1, surah.ayahCount.coerceAtLeast(1))
                if (continuousMushafMode) {
                    val chunkIdx = ((targetAyah - 1) / 12).coerceAtLeast(0)
                    val listIndex = (headerCount + chunkIdx).coerceAtLeast(0)
                    val layout = chunkTextLayouts[chunkIdx]
                    val charOffset = chunkAyahOffsets[chunkIdx]?.get(targetAyah)
                    if (layout != null && charOffset != null && charOffset <= layout.layoutInput.text.length) {
                        val line = layout.getLineForOffset(charOffset)
                        val lineTopPx = layout.getLineTop(line).toInt()
                        val headerOffsetPx = with(density) { 48.dp.roundToPx() }
                        val cushionPx = with(density) { 88.dp.roundToPx() }
                        listState.animateScrollToItem(
                            index = listIndex,
                            scrollOffset = (lineTopPx + headerOffsetPx - cushionPx).coerceAtLeast(0)
                        )
                    } else {
                        listState.animateScrollToItem(listIndex)
                    }
                } else {
                    listState.animateScrollToItem((headerCount + (targetAyah - 1)).coerceAtLeast(0))
                }
            }
        }

        fun copyAyahWithAttribution(ayah: Ayah) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = "﴿${ayah.arabicText}﴾ [${surah.nameArabic}: ${ayah.numberInSurah}]"
            clipboard?.setPrimaryClip(ClipData.newPlainText("Ayah", text))
            showTransientFeedback(
                if (strings.language == AppLanguage.AR) "تم نسخ الآية ${ayah.numberInSurah}" else "Copied Ayah ${ayah.numberInSurah}"
            )
        }

        fun openShareCard(ayah: Ayah) {
            sharePayload = ShareCardPayload(
                categoryLabel = "${surah.nameArabic} • ${strings.ayahWord} ${ayah.numberInSurah}",
                mainTextArabic = "﴿${ayah.arabicText}﴾",
                attributionArabic = "تلاوة وتدبّر — تطبيق نُور الأَبَد",
                reflectionHint = ayah.tafsirText?.take(120)
            )
        }

        val selectedTafsirAyah = selectedTafsirAyahNumber?.let { num ->
            surah.ayahs.firstOrNull { it.numberInSurah == num }
        }
        val selectedMushafAyah = selectedMushafAyahNumber?.let { num ->
            surah.ayahs.firstOrNull { it.numberInSurah == num }
        }

        val readerBgModifier = if (quranSepiaMode) Modifier.background(Color(0xFFF3E6CE)) else Modifier

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(readerBgModifier),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = adaptive.contentMaxWidth.coerceAtMost(760.dp))
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AnimatedVisibility(visible = !immersiveReadingMode) {
                    SurahReaderTopBar(
                        surah = surah,
                        currentJuz = currentJuz,
                        visibleAyahNumber = visibleAyahNumber,
                        readingProgressFraction = readingProgressFraction,
                        continuousMushafMode = continuousMushafMode,
                        quranSepiaMode = quranSepiaMode,
                        quranFontSizeSp = quranFontSizeSp,
                        hideWordsForHifzTest = hideWordsForHifzTest,
                        showReadingToolsTray = showReadingToolsTray,
                        copiedFeedback = copiedFeedback,
                        bookmarkedCount = bookmarkedAyahKeys.size,
                        activeReciter = activeReciter,
                        favoriteReciters = favoriteReciters,
                        lightingMode = lightingMode,
                        ambientSoundState = ambientSoundState,
                        onBack = onBack,
                        onToggleReadingMode = onToggleReadingMode,
                        onOpenJumpSheet = { showJumpSheet = true },
                        onEnterImmersiveMode = {
                            immersiveReadingMode = true
                            showReadingToolsTray = false
                        },
                        onToggleReadingToolsTray = { showReadingToolsTray = !showReadingToolsTray },
                        onOpenBookmarksSheet = { showBookmarksSheet = true },
                        onAdjustFontSize = onAdjustFontSize,
                        onToggleAmbientMute = onToggleAmbientMute,
                        onCycleLightingMode = onCycleLightingMode,
                        onToggleHifzQuiz = { hideWordsForHifzTest = !hideWordsForHifzTest },
                        onToggleQuranSepia = onToggleQuranSepia,
                        onOpenReciterPicker = onOpenReciterPicker,
                        onSelectReciter = onSelectReciter
                    )
                }

                AnimatedVisibility(visible = immersiveReadingMode) {
                    SurahImmersiveStatusBar(
                        surahNameArabic = surah.nameArabic,
                        visibleAyahNumber = visibleAyahNumber,
                        readingProgressFraction = readingProgressFraction,
                        onExitImmersive = { immersiveReadingMode = false }
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("quran_ayah_list"),
                    contentPadding = PaddingValues(
                        start = adaptive.horizontalPadding,
                        top = 14.dp,
                        end = adaptive.horizontalPadding,
                        bottom = 18.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (surah.hasBismillah) {
                        item(key = "bismillah") {
                            NoorQuietCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = noorColors.goldPrimary.copy(alpha = 0.06f),
                                borderColor = noorColors.goldPrimary.copy(alpha = 0.28f)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                    }

                    if (surah.ayahs.isEmpty()) {
                        item {
                            EditorialEmptyState(
                                title = strings.quranErrorTitle,
                                subtitle = strings.errorDefault,
                                modifier = Modifier.testTag("quran_empty_ayahs")
                            )
                        }
                    } else if (continuousMushafMode) {
                        items(
                            count = mushafChunks.size,
                            key = { idx -> "mushaf_chunk_$idx" },
                            contentType = { "mushaf_chunk" }
                        ) { chunkIdx ->
                            ConnectedMushafChunkCard(
                                surah = surah,
                                chunkIdx = chunkIdx,
                                chunkAyahs = mushafChunks[chunkIdx],
                                quranFontSizeSp = quranFontSizeSp,
                                selectedMushafAyahNumber = selectedMushafAyahNumber,
                                bookmarkedAyahKeys = bookmarkedAyahKeys,
                                recitationState = recitationState,
                                hideWordsForHifzTest = hideWordsForHifzTest,
                                revealedHifzAyahs = revealedHifzAyahs,
                                onRevealHifzAyah = { ayahNum -> revealedHifzAyahs[ayahNum] = true },
                                onSelectMushafAyah = { ayahNum -> selectedMushafAyahNumber = ayahNum },
                                onMarkAyahRead = onMarkAyahRead,
                                onUpdateChunkOffsets = { idx, offsets -> chunkAyahOffsets[idx] = offsets },
                                onUpdateChunkLayout = { idx, layout -> chunkTextLayouts[idx] = layout }
                            )
                        }
                    } else {
                        items(
                            items = surah.ayahs,
                            key = { it.numberInSurah },
                            contentType = { "ayah_card" }
                        ) { ayah ->
                            AyahCardItem(
                                surah = surah,
                                ayah = ayah,
                                quranFontSizeSp = quranFontSizeSp,
                                isBookmarked = bookmarkedAyahKeys.contains("${surah.id}:${ayah.numberInSurah}"),
                                isTafsirLoading = isTafsirLoading,
                                recitationState = recitationState,
                                hideWordsForHifzTest = hideWordsForHifzTest,
                                isRevealed = revealedHifzAyahs[ayah.numberInSurah] == true,
                                onRevealHifzAyah = { revealedHifzAyahs[ayah.numberInSurah] = true },
                                onMarkAyahRead = onMarkAyahRead,
                                onOpenTafsir = { selectedTafsirAyahNumber = it },
                                onToggleBookmarkAyah = onToggleBookmarkAyah,
                                onCopyAyah = ::copyAyahWithAttribution,
                                onOpenShareCard = ::openShareCard,
                                onUpdateHifzLoop = onUpdateHifzLoop,
                                onShowTransientFeedback = { showTransientFeedback(it, 2000L) },
                                onPlayOrToggleAyah = onPlayOrToggleAyah
                            )
                        }
                    }

                    item(key = "surah_footer_nav") {
                        SurahFooterNavigationRow(
                            currentSurahId = surah.id,
                            allSurahs = allSurahs,
                            onOpenSurah = onOpenSurah
                        )
                    }
                }

                AnimatedVisibility(visible = continuousMushafMode && selectedMushafAyah != null) {
                    selectedMushafAyah?.let { ayah ->
                        MushafSelectedAyahBar(
                            surah = surah,
                            ayah = ayah,
                            isBookmarked = bookmarkedAyahKeys.contains("${surah.id}:${ayah.numberInSurah}"),
                            recitationState = recitationState,
                            onPlayOrToggleAyah = { ayahNum -> onPlayOrToggleAyah(surah, ayahNum) },
                            onOpenTafsir = { ayahNum -> selectedTafsirAyahNumber = ayahNum },
                            onToggleBookmark = onToggleBookmarkAyah,
                            onCopyAyah = ::copyAyahWithAttribution,
                            onOpenShareCard = ::openShareCard
                        )
                    }
                }

                AnimatedVisibility(visible = !immersiveReadingMode) {
                    QuranInteractiveMediaPlayerDock(
                        surah = surah,
                        activeReciter = activeReciter,
                        recitationState = recitationState,
                        playbackSpeed = playbackSpeed,
                        hideWordsForHifzTest = hideWordsForHifzTest,
                        onToggleHideWordsForHifzTest = { hideWordsForHifzTest = !hideWordsForHifzTest },
                        onUpdateHifzLoop = { enabled, start, end, reps ->
                            onUpdateHifzLoop(enabled, start, end, reps, surah.ayahCount)
                        },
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
        }

        if (selectedTafsirAyah != null) {
            QuranTafsirBottomSheet(
                surah = surah,
                ayah = selectedTafsirAyah,
                isBookmarked = bookmarkedAyahKeys.contains("${surah.id}:${selectedTafsirAyah.numberInSurah}"),
                isTafsirLoading = isTafsirLoading,
                tafsirLoadError = tafsirLoadError,
                onRetryTafsir = onRetryTafsir,
                onSelectAyahNumber = { nextNum -> selectedTafsirAyahNumber = nextNum },
                onToggleBookmark = { onToggleBookmarkAyah(selectedTafsirAyah.numberInSurah) },
                onCopyAyah = { copyAyahWithAttribution(selectedTafsirAyah) },
                onShareAyahCard = { openShareCard(selectedTafsirAyah) },
                onSaveReflection = { note ->
                    onSaveAyahReflection(
                        surah.nameArabic,
                        selectedTafsirAyah.numberInSurah,
                        selectedTafsirAyah.arabicText,
                        note
                    )
                },
                onDismiss = { selectedTafsirAyahNumber = null }
            )
        }

        if (showJumpSheet) {
            JumpToAyahBottomSheet(
                surah = surah,
                currentAyahNumber = visibleAyahNumber,
                onJumpToAyah = { targetNum ->
                    scope.launch {
                        val idx = if (continuousMushafMode) {
                            headerCount + ((targetNum - 1) / 12)
                        } else {
                            headerCount + (targetNum - 1)
                        }
                        listState.animateScrollToItem(idx.coerceAtLeast(0))
                        if (continuousMushafMode) {
                            selectedMushafAyahNumber = targetNum
                        }
                        onMarkAyahRead(targetNum)
                    }
                },
                onDismiss = { showJumpSheet = false }
            )
        }

        if (showBookmarksSheet) {
            BookmarkedAyahsBottomSheet(
                surahs = allSurahs,
                bookmarkedAyahKeys = bookmarkedAyahKeys,
                onSelectBookmark = { targetSurahId, targetAyahNum ->
                    if (targetSurahId == surah.id) {
                        scope.launch {
                            val idx = if (continuousMushafMode) {
                                headerCount + ((targetAyahNum - 1) / 12)
                            } else {
                                headerCount + (targetAyahNum - 1)
                            }
                            listState.animateScrollToItem(idx.coerceAtLeast(0))
                            if (continuousMushafMode) selectedMushafAyahNumber = targetAyahNum
                            onMarkAyahRead(targetAyahNum)
                        }
                    } else {
                        onOpenSurah(targetSurahId, targetAyahNum)
                    }
                },
                onRemoveBookmark = onRemoveBookmarkedAyah,
                onDismiss = { showBookmarksSheet = false }
            )
        }

        sharePayload?.let { payload ->
            ShareCardDesignerSheet(
                payload = payload,
                onDismiss = { sharePayload = null }
            )
        }
    }
}
