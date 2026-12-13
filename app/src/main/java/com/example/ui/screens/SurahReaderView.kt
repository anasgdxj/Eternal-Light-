package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedQuranData
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.engine.ShareCardPayload
import com.example.domain.engine.SmartHapticEngine
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.Ayah
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.QuranInteractiveMediaPlayerDock
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.ShareCardDesignerSheet
import com.example.ui.components.ThemeModeToggleChip
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.quranVerseTextStyle
import com.example.ui.theme.tabularNumerals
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

        val mushafChunks = remember(surah.id, surah.ayahs) {
            surah.ayahs.chunked(12)
        }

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
            val listIndex = if (continuousMushafMode) {
                headerCount + ((clamped - 1) / 12)
            } else {
                headerCount + (clamped - 1)
            }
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
                    val listIndex = (headerCount + (targetAyah - 1)).coerceAtLeast(0)
                    listState.animateScrollToItem(listIndex)
                }
            }
        }

        fun copyAyahWithAttribution(ayah: Ayah) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val text = "﴿${ayah.arabicText}﴾ [${surah.nameArabic}: ${ayah.numberInSurah}]"
            clipboard?.setPrimaryClip(ClipData.newPlainText("Ayah", text))
            val msg = if (strings.language == AppLanguage.AR) {
                "تم نسخ الآية ${ayah.numberInSurah}"
            } else {
                "Copied Ayah ${ayah.numberInSurah}"
            }
            showTransientFeedback(msg)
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

        val readerBgModifier = if (quranSepiaMode) {
            Modifier.background(Color(0xFFF3E6CE))
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(readerBgModifier),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AnimatedVisibility(visible = !immersiveReadingMode) {
                    Surface(
                        color = if (quranSepiaMode) readerNoorColors.glassSurface else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, noorColors.glassBorder)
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
                                        onClick = { showJumpSheet = true },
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
                                        onClick = {
                                            immersiveReadingMode = true
                                            showReadingToolsTray = false
                                        },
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
                                        onClick = { showReadingToolsTray = !showReadingToolsTray },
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
                                            text = copiedFeedback.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = noorColors.goldPrimary
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = noorColors.subtleDivider,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showBookmarksSheet = true }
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
                                                text = "${strings.bookmarkLabel} (${bookmarkedAyahKeys.size})",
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
                                            onClick = { hideWordsForHifzTest = !hideWordsForHifzTest },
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
                                            modifier = Modifier.testTag("reciter_picker_button")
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

                AnimatedVisibility(visible = immersiveReadingMode) {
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
                                text = "${surah.nameArabic} • ${strings.ayahWord} $visibleAyahNumber",
                                style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                                color = noorColors.goldPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = noorColors.glassSurface,
                                border = BorderStroke(0.8.dp, noorColors.goldPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { immersiveReadingMode = false }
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

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("quran_ayah_list"),
                    contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (surah.hasBismillah) {
                        item(key = "bismillah") {
                            SanctuaryCard(
                                modifier = Modifier.fillMaxWidth(),
                                highlighted = true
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
                            val chunkAyahs = mushafChunks[chunkIdx]
                            val chunkStartJuz = QuranSearchHelper.lookupJuzForAyah(
                                surah.id,
                                chunkAyahs.first().numberInSurah
                            )
                            val playingAyahInChunk = chunkAyahs.firstOrNull {
                                recitationState.surahId == surah.id &&
                                    recitationState.ayahNumber == it.numberInSurah &&
                                    recitationState.status != AudioPlaybackStatus.IDLE
                            }
                            SanctuaryCard(
                                highlighted = playingAyahInChunk != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mushaf_page_chunk_$chunkIdx")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LuminousPillBadge(text = "${strings.juzWord} $chunkStartJuz")
                                    Text(
                                        text = if (playingAyahInChunk != null) {
                                            "${strings.playLabel} • ${strings.ayahWord} ${playingAyahInChunk.numberInSurah}"
                                        } else {
                                            if (strings.language == AppLanguage.AR) "اضغط على أي آية" else "Tap any Ayah"
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                        color = if (playingAyahInChunk != null) noorColors.goldPrimary else noorColors.textSecondary,
                                        fontWeight = if (playingAyahInChunk != null) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))

                                val recordedOffsets = remember(chunkIdx, surah.id) { mutableMapOf<Int, Int>() }
                                recordedOffsets.clear()
                                val annotatedMushaf = buildAnnotatedString {
                                    chunkAyahs.forEachIndexed { idx, ayah ->
                                        recordedOffsets[ayah.numberInSurah] = length
                                        val isPlayingThis = recitationState.surahId == surah.id &&
                                            recitationState.ayahNumber == ayah.numberInSurah &&
                                            recitationState.status != AudioPlaybackStatus.IDLE
                                        val isSelected = selectedMushafAyahNumber == ayah.numberInSurah
                                        val isBookmarked = bookmarkedAyahKeys.contains("${surah.id}:${ayah.numberInSurah}")
                                        val isRevealed = revealedHifzAyahs[ayah.numberInSurah] == true

                                        val verseColor = when {
                                            isPlayingThis -> noorColors.goldPrimary
                                            isSelected -> noorColors.goldPrimary
                                            else -> noorColors.textPrimary
                                        }
                                        val verseBg = when {
                                            isPlayingThis -> noorColors.goldPrimary.copy(alpha = 0.22f)
                                            isSelected -> noorColors.goldPrimary.copy(alpha = 0.12f)
                                            else -> Color.Transparent
                                        }
                                        val verseWeight = if (isPlayingThis || isBookmarked) FontWeight.SemiBold else null
                                        val displayVerse = if (hideWordsForHifzTest && !isRevealed && !isPlayingThis) {
                                            val words = ayah.arabicText.split(" ")
                                            val preview = words.take(2).joinToString(" ")
                                            "$preview ••••••"
                                        } else {
                                            ayah.arabicText
                                        }

                                        withLink(
                                            LinkAnnotation.Clickable(
                                                tag = "ayah_${ayah.numberInSurah}",
                                                styles = TextLinkStyles(
                                                    style = SpanStyle(
                                                        color = verseColor,
                                                        background = verseBg,
                                                        fontWeight = verseWeight
                                                    )
                                                ),
                                                linkInteractionListener = {
                                                    SmartHapticEngine.triggerSelectionClick(context)
                                                    if (hideWordsForHifzTest && !isRevealed) {
                                                        revealedHifzAyahs[ayah.numberInSurah] = true
                                                    }
                                                    selectedMushafAyahNumber = ayah.numberInSurah
                                                    onMarkAyahRead(ayah.numberInSurah)
                                                }
                                            )
                                        ) {
                                            append(displayVerse)
                                            append(" ")
                                            withStyle(
                                                SpanStyle(
                                                    color = noorColors.goldPrimary,
                                                    background = verseBg,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append("﴿${QuranSearchHelper.toArabicIndicDigits(ayah.numberInSurah)}﴾")
                                            }
                                        }
                                        if (idx < chunkAyahs.lastIndex) {
                                            append("  ")
                                        }
                                    }
                                }
                                LaunchedEffect(chunkIdx, annotatedMushaf.text) {
                                    chunkAyahOffsets[chunkIdx] = recordedOffsets.toMap()
                                }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = annotatedMushaf,
                                        style = quranVerseTextStyle(quranFontSizeSp),
                                        textAlign = TextAlign.Start,
                                        onTextLayout = { layout -> chunkTextLayouts[chunkIdx] = layout },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = surah.ayahs,
                            key = { it.numberInSurah },
                            contentType = { "ayah_card" }
                        ) { ayah ->
                            val isPlayingThis = recitationState.surahId == surah.id &&
                                recitationState.ayahNumber == ayah.numberInSurah &&
                                recitationState.status != AudioPlaybackStatus.IDLE
                            val isBookmarked = bookmarkedAyahKeys.contains("${surah.id}:${ayah.numberInSurah}")
                            val prevAyahJuz = if (ayah.numberInSurah > 1) {
                                QuranSearchHelper.lookupJuzForAyah(surah.id, ayah.numberInSurah - 1)
                            } else null
                            val ayahJuz = QuranSearchHelper.lookupJuzForAyah(surah.id, ayah.numberInSurah)
                            val isJuzBoundary = prevAyahJuz != null && ayahJuz != prevAyahJuz
                            val isRevealed = revealedHifzAyahs[ayah.numberInSurah] == true
                            val hifz = recitationState.hifzLoop
                            val isInHifzRange = hifz.enabled &&
                                ayah.numberInSurah in hifz.startAyah..hifz.endAyah

                            if (isJuzBoundary) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    LuminousPillBadge(text = "${strings.juzWord} $ayahJuz")
                                }
                            }

                            SanctuaryCard(
                                highlighted = isPlayingThis || isBookmarked,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ayah_card_${surah.id}_${ayah.numberInSurah}")
                            ) {
                                val textColor by animateColorAsState(
                                    targetValue = if (isPlayingThis) noorColors.goldPrimary else noorColors.textPrimary,
                                    animationSpec = tween(220),
                                    label = "ayah_highlight_color"
                                )

                                if (isBookmarked || isInHifzRange) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isBookmarked) {
                                            LuminousPillBadge(text = strings.bookmarkLabel, icon = Icons.Rounded.Bookmark)
                                        }
                                        if (isInHifzRange) {
                                            LuminousPillBadge(
                                                text = if (strings.language == AppLanguage.AR) "حلقة الحفظ" else "Loop",
                                                icon = Icons.Rounded.Repeat
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                val displayedText = if (hideWordsForHifzTest && !isRevealed && !isPlayingThis) {
                                    val words = ayah.arabicText.split(" ")
                                    val preview = words.take(3).joinToString(" ")
                                    "$preview  ••••"
                                } else {
                                    "${ayah.arabicText} ﴿${QuranSearchHelper.toArabicIndicDigits(ayah.numberInSurah)}﴾"
                                }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = displayedText,
                                        style = quranVerseTextStyle(quranFontSizeSp),
                                        color = textColor,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onMarkAyahRead(ayah.numberInSurah)
                                                if (hideWordsForHifzTest && !isRevealed) {
                                                    revealedHifzAyahs[ayah.numberInSurah] = true
                                                }
                                            }
                                            .testTag("quran_ayah_text_${surah.id}_${ayah.numberInSurah}")
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = {
                                                onMarkAyahRead(ayah.numberInSurah)
                                                selectedTafsirAyahNumber = ayah.numberInSurah
                                            },
                                            modifier = Modifier.testTag("tafsir_button_${ayah.numberInSurah}")
                                        ) {
                                            Text(
                                                text = if (isTafsirLoading) "${strings.tafsirLabel}…" else strings.tafsirLabel,
                                                color = noorColors.goldPrimary,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }

                                        IconButton(
                                            onClick = { onToggleBookmarkAyah(ayah.numberInSurah) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("bookmark_ayah_${ayah.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = strings.bookmarkLabel,
                                                tint = if (isBookmarked) noorColors.goldPrimary else noorColors.textSecondary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { copyAyahWithAttribution(ayah) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("copy_ayah_${ayah.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = strings.copyLabel,
                                                tint = noorColors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { openShareCard(ayah) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("share_ayah_${ayah.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = strings.shareLabel,
                                                tint = noorColors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val curStart = hifz.startAyah.coerceIn(1, surah.ayahCount)
                                                val curEnd = hifz.endAyah.coerceIn(curStart, surah.ayahCount)
                                                val newStart = if (!hifz.enabled || ayah.numberInSurah < curStart) {
                                                    ayah.numberInSurah
                                                } else {
                                                    curStart
                                                }
                                                val newEnd = ayah.numberInSurah.coerceAtLeast(newStart).coerceAtLeast(
                                                    if (hifz.enabled) curEnd else ayah.numberInSurah
                                                )
                                                onUpdateHifzLoop(true, newStart, newEnd, hifz.repeatPerAyah, surah.ayahCount)
                                                showTransientFeedback("$newStart – $newEnd", 2000L)
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("hifz_mark_ayah_${ayah.numberInSurah}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Repeat,
                                                contentDescription = null,
                                                tint = if (isInHifzRange) noorColors.goldPrimary else noorColors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isPlayingThis) noorColors.goldPrimary else noorColors.goldPrimary.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onPlayOrToggleAyah(surah, ayah.numberInSurah) }
                                            .testTag("play_ayah_${ayah.numberInSurah}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val icon = if (isPlayingThis && recitationState.status == AudioPlaybackStatus.PLAYING) {
                                                Icons.Rounded.Pause
                                            } else {
                                                Icons.Rounded.PlayArrow
                                            }
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = strings.playLabel,
                                                tint = if (isPlayingThis) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = if (isPlayingThis && recitationState.status == AudioPlaybackStatus.PLAYING) strings.pauseLabel else strings.playLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isPlayingThis) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "surah_footer_nav") {
                        val prevSurah = allSurahs.firstOrNull { it.id == surah.id - 1 }
                        val nextSurah = allSurahs.firstOrNull { it.id == surah.id + 1 }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (prevSurah != null) {
                                OutlinedButton(
                                    onClick = { onOpenSurah(prevSurah.id, 1) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.75.dp, noorColors.glassBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("prev_surah_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = strings.prevSurahLabel,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = prevSurah.nameArabic,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (nextSurah != null) {
                                Button(
                                    onClick = { onOpenSurah(nextSurah.id, 1) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = noorColors.goldPrimary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("next_surah_button")
                                ) {
                                    Text(
                                        text = nextSurah.nameArabic,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = strings.nextSurahLabel,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = continuousMushafMode && selectedMushafAyah != null) {
                    selectedMushafAyah?.let { ayah ->
                        val isBookmarked = bookmarkedAyahKeys.contains("${surah.id}:${ayah.numberInSurah}")
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.9.dp, noorColors.goldPrimary.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("mushaf_selected_ayah_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val isSelectedPlaying = recitationState.surahId == surah.id &&
                                    recitationState.ayahNumber == ayah.numberInSurah &&
                                    recitationState.status == AudioPlaybackStatus.PLAYING
                                Text(
                                    text = "${strings.ayahWord} ${ayah.numberInSurah}",
                                    style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                    color = noorColors.goldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { onPlayOrToggleAyah(surah, ayah.numberInSurah) }
                                    ) {
                                        Text(
                                            text = if (isSelectedPlaying) strings.pauseLabel else strings.playLabel,
                                            color = noorColors.goldPrimary
                                        )
                                    }
                                    TextButton(
                                        onClick = { selectedTafsirAyahNumber = ayah.numberInSurah }
                                    ) {
                                        Text(strings.tafsirLabel, color = noorColors.textPrimary)
                                    }
                                    IconButton(
                                        onClick = { onToggleBookmarkAyah(ayah.numberInSurah) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = strings.bookmarkLabel,
                                            tint = noorColors.goldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { copyAyahWithAttribution(ayah) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = strings.copyLabel,
                                            tint = noorColors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { openShareCard(ayah) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = strings.shareLabel,
                                            tint = noorColors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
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
                onRemoveBookmark = { targetSurahId, targetAyahNum ->
                    onRemoveBookmarkedAyah(targetSurahId, targetAyahNum)
                },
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
