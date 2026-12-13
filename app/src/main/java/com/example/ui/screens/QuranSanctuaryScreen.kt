package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedQuranData
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.engine.SmartHapticEngine
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.Ayah
import com.example.domain.model.QuranAudioDownloadState
import com.example.domain.model.RecitationState
import com.example.domain.model.Reciter
import com.example.domain.model.Surah
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialErrorState
import com.example.ui.components.EditorialLoadingState
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.QuranIndexMiniMediaPlayer
import com.example.ui.components.SanctuaryCard
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AnasqorLargeTitleHeader
import com.example.ui.theme.AnasqorStickyCollapsedBar
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.rememberIsHeaderCollapsed
import com.example.ui.theme.tabularNumerals

private enum class QuranFilterMode(val labelArabic: String) {
    ALL("الكل"),
    FAVORITES("المفضلة"),
    MECCAN("مكية"),
    MEDINAN("مدنية"),
    VIRTUES("الأوراد المأثورة"),
    BY_JUZ("الأجزاء");

    fun localizedLabel(strings: AppStrings): String =
        if (strings.language == AppLanguage.AR) labelArabic else when (this) {
            ALL -> strings.quranFilterAll
            FAVORITES -> strings.quranFilterFavorites
            MECCAN -> "Meccan"
            MEDINAN -> "Medinan"
            VIRTUES -> "Recommended"
            BY_JUZ -> strings.quranFilterJuz
        }
}

private data class AyahSearchMatch(
    val surah: Surah,
    val ayah: Ayah
)

@Composable
fun QuranSanctuaryScreen(
    selectedSurahId: Int?,
    surahs: List<Surah>,
    isQuranLoading: Boolean,
    quranLoadError: String?,
    isTafsirLoading: Boolean,
    tafsirLoadError: String?,
    requestedAyahScroll: Int?,
    onConsumeRequestedAyahScroll: () -> Unit,
    onRetryTafsir: () -> Unit,
    searchQuery: String,
    lastReadSurahId: Int,
    lastReadAyahNumber: Int,
    quranFontSizeSp: Float,
    continuousMushafMode: Boolean,
    quranSepiaMode: Boolean = false,
    bookmarkedAyahKeys: Set<String>,
    favoriteSurahIds: Set<Int>,
    selectedReciterId: String,
    favoriteReciterIds: Set<String>,
    playbackSpeed: Float,
    recitationState: RecitationState,
    quranAudioDownloadState: QuranAudioDownloadState,
    lightingMode: NoorLightingMode,
    ambientSoundState: AmbientSoundState,
    onCycleLightingMode: () -> Unit,
    onToggleAmbientMute: () -> Unit,
    onToggleReadingMode: () -> Unit,
    onToggleQuranSepia: () -> Unit = {},
    onToggleBookmarkAyah: (Int, Int) -> Unit,
    onToggleFavoriteSurah: (Int) -> Unit,
    onSaveAyahReflection: (String, Int, String, String) -> Unit,
    onMarkAyahRead: (Int, Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenSurah: (Int, Int?) -> Unit,
    onCloseSurah: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onToggleFavoriteReciter: (String) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onCycleRepeatMode: () -> Unit,
    onUpdateHifzLoop: (Boolean, Int, Int, Int, Int) -> Unit,
    onPlayNextAyah: (Surah) -> Unit,
    onPlayPreviousAyah: (Surah) -> Unit,
    onSeekRecitation: (Float) -> Unit,
    onPlayOrToggleAyah: (Surah, Int) -> Unit,
    onStopRecitation: () -> Unit,
    onRefreshQuranAudioDownload: (Surah, Reciter) -> Unit,
    onDownloadQuranSurahAudio: (Surah, Reciter) -> Unit,
    onCancelQuranSurahAudioDownload: (Surah, Reciter) -> Unit,
    onDeleteQuranSurahAudio: (Surah, Reciter) -> Unit,
    initialFilterKey: String? = null,
    onConsumeInitialFilterKey: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    if (surahs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isQuranLoading) {
                EditorialLoadingState(message = strings.quranLoadingText)
            } else {
                EditorialErrorState(
                    title = strings.quranErrorTitle,
                    message = quranLoadError ?: strings.errorDefault
                )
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
            allSurahs = surahs,
            activeReciter = activeReciter,
            quranFontSizeSp = quranFontSizeSp,
            continuousMushafMode = continuousMushafMode,
            quranSepiaMode = quranSepiaMode,
            bookmarkedAyahKeys = bookmarkedAyahKeys,
            favoriteReciterIds = favoriteReciterIds,
            playbackSpeed = playbackSpeed,
            recitationState = recitationState,
            quranAudioDownloadState = quranAudioDownloadState,
            isTafsirLoading = isTafsirLoading,
            tafsirLoadError = tafsirLoadError,
            requestedAyahScroll = requestedAyahScroll,
            onConsumeRequestedAyahScroll = onConsumeRequestedAyahScroll,
            onRetryTafsir = onRetryTafsir,
            lightingMode = lightingMode,
            ambientSoundState = ambientSoundState,
            onCycleLightingMode = onCycleLightingMode,
            onToggleAmbientMute = onToggleAmbientMute,
            onToggleReadingMode = onToggleReadingMode,
            onToggleQuranSepia = onToggleQuranSepia,
            onToggleBookmarkAyah = { ayahNum -> onToggleBookmarkAyah(activeSurah.id, ayahNum) },
            onRemoveBookmarkedAyah = onToggleBookmarkAyah,
            onSaveAyahReflection = onSaveAyahReflection,
            onBack = onCloseSurah,
            onOpenSurah = onOpenSurah,
            onMarkAyahRead = { ayahNum -> onMarkAyahRead(activeSurah.id, ayahNum) },
            onAdjustFontSize = onAdjustFontSize,
            onSelectReciter = onSelectReciter,
            onOpenReciterPicker = { showReciterSheet = true },
            onSetPlaybackSpeed = onSetPlaybackSpeed,
            onCycleRepeatMode = onCycleRepeatMode,
            onUpdateHifzLoop = onUpdateHifzLoop,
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
            bookmarkedAyahKeys = bookmarkedAyahKeys,
            favoriteSurahIds = favoriteSurahIds,
            activeReciter = activeReciter,
            playbackSpeed = playbackSpeed,
            recitationState = recitationState,
            ambientSoundState = ambientSoundState,
            onToggleAmbientMute = onToggleAmbientMute,
            onToggleBookmarkAyah = onToggleBookmarkAyah,
            onToggleFavoriteSurah = onToggleFavoriteSurah,
            onSearchChange = onSearchChange,
            onOpenSurah = onOpenSurah,
            onPlayOrToggleAyah = onPlayOrToggleAyah,
            onStopRecitation = onStopRecitation,
            onSetPlaybackSpeed = onSetPlaybackSpeed,
            onOpenReciterPicker = { showReciterSheet = true },
            initialFilterKey = initialFilterKey,
            onConsumeInitialFilterKey = onConsumeInitialFilterKey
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
    bookmarkedAyahKeys: Set<String>,
    favoriteSurahIds: Set<Int>,
    activeReciter: Reciter,
    playbackSpeed: Float,
    recitationState: RecitationState,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onToggleBookmarkAyah: (Int, Int) -> Unit,
    onToggleFavoriteSurah: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenSurah: (Int, Int?) -> Unit,
    onPlayOrToggleAyah: (Surah, Int) -> Unit,
    onStopRecitation: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onOpenReciterPicker: () -> Unit,
    initialFilterKey: String? = null,
    onConsumeInitialFilterKey: () -> Unit = {}
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var activeFilter by remember { mutableStateOf(QuranFilterMode.ALL) }
    var selectedJuz by remember { mutableIntStateOf(1) }
    var showBookmarksSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialFilterKey) {
        when (initialFilterKey) {
            "by_juz" -> {
                activeFilter = QuranFilterMode.BY_JUZ
                onConsumeInitialFilterKey()
            }
            "favorites" -> {
                activeFilter = QuranFilterMode.FAVORITES
                onConsumeInitialFilterKey()
            }
            "recitations" -> {
                activeFilter = QuranFilterMode.ALL
                onOpenReciterPicker()
                onConsumeInitialFilterKey()
            }
        }
    }

    val normalizedSurahHeaders = remember(surahs) {
        surahs.associate { surah ->
            surah.id to (
                QuranSearchHelper.normalizeArabicForSearch(surah.nameArabic) + " " +
                    QuranSearchHelper.normalizeArabicForSearch(surah.subtitleArabic)
                )
        }
    }

    val normalizedQuery = remember(searchQuery) {
        QuranSearchHelper.normalizeArabicForSearch(searchQuery)
    }

    val matchingAyahs = remember(normalizedQuery, surahs) {
        if (normalizedQuery.length < 2) {
            emptyList()
        } else {
            buildList {
                outer@ for (surah in surahs) {
                    for (ayah in surah.ayahs) {
                        if (QuranSearchHelper.matchesArabicQuery(ayah.arabicText, normalizedQuery)) {
                            add(AyahSearchMatch(surah = surah, ayah = ayah))
                            if (size >= 20) break@outer
                        }
                    }
                }
            }
        }
    }

    val filteredSurahs = remember(
        normalizedQuery,
        surahs,
        activeFilter,
        selectedJuz,
        favoriteSurahIds,
        normalizedSurahHeaders,
        matchingAyahs
    ) {
        val base = when (activeFilter) {
            QuranFilterMode.ALL -> surahs
            QuranFilterMode.FAVORITES -> surahs.filter { favoriteSurahIds.contains(it.id) }
            QuranFilterMode.MECCAN -> surahs.filter { it.revelationTypeArabic.contains("مكية") }
            QuranFilterMode.MEDINAN -> surahs.filter { it.revelationTypeArabic.contains("مدنية") }
            QuranFilterMode.VIRTUES -> surahs.filter { QuranSearchHelper.virtueSurahIds.contains(it.id) }
            QuranFilterMode.BY_JUZ -> {
                val range = QuranSearchHelper.surahRangeForJuz(selectedJuz)
                surahs.filter { it.id in range }
            }
        }

        if (normalizedQuery.isEmpty()) {
            base
        } else {
            val trimmedRaw = searchQuery.trim()
            val matchedSurahIdsFromAyahs = matchingAyahs.map { it.surah.id }.toSet()
            base.filter { surah ->
                val header = normalizedSurahHeaders[surah.id].orEmpty()
                header.contains(normalizedQuery) ||
                    surah.id.toString() == trimmedRaw ||
                    matchedSurahIdsFromAyahs.contains(surah.id)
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

    val favSurahs = remember(surahs, favoriteSurahIds) {
        if (favoriteSurahIds.isEmpty()) emptyList() else surahs.filter { favoriteSurahIds.contains(it.id) }
    }

    val listState = rememberLazyListState()
    val isHeaderCollapsed = rememberIsHeaderCollapsed(listState, thresholdPx = 68)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "quran_large_header", contentType = "large_title") {
                AnasqorLargeTitleHeader(
                    title = strings.quranHubTitle,
                    subtitle = strings.mushafCardSubtitle,
                    isCollapsed = isHeaderCollapsed,
                    trailingActions = {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(0.5.dp, noorColors.subtleDivider),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    SmartHapticEngine.triggerUiTick(context)
                                    showBookmarksSheet = true
                                }
                                .testTag("index_bookmarks_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmarks,
                                    contentDescription = strings.bookmarkLabel,
                                    tint = noorColors.goldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${bookmarkedAyahKeys.size}",
                                    style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                                    color = noorColors.goldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        AmbientSoundControlPill(
                            soundState = ambientSoundState,
                            onToggleMute = onToggleAmbientMute,
                            compact = true
                        )
                    }
                )
            }

            item {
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
                        text = if (strings.language == AppLanguage.AR) {
                            "مصدر النص العثماني: مشروع تنزيل (Tanzil) — الإصدار 1.1"
                        } else {
                            "Source: Tanzil Uthmani Script — v1.1"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item {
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
                    onOpenSurah = { onOpenSurah(playerSurah.id, targetAyah) }
                )
            }

            item {
                SanctuaryCard(
                    highlighted = true,
                    onClick = { onOpenSurah(lastSurah.id, lastReadAyahNumber) },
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
                                text = strings.continueReadingLabel,
                                icon = Icons.Rounded.Bookmark
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = lastSurah.nameArabic,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                                    color = noorColors.textPrimary
                                )
                            }
                            Text(
                                text = "${strings.ayahWord} $lastReadAyahNumber • ${strings.juzWord} ${QuranSearchHelper.lookupJuzForAyah(lastSurah.id, lastReadAyahNumber)}",
                                style = MaterialTheme.typography.bodyMedium.tabularNumerals(),
                                color = noorColors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = strings.continueReadingLabel,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            if (favSurahs.isNotEmpty() && searchQuery.isBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.quranFilterFavorites,
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(favSurahs, key = { "quick_fav_${it.id}" }) { favSurah ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        val resume = if (favSurah.id == lastReadSurahId) lastReadAyahNumber else null
                                        onOpenSurah(favSurah.id, resume)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = favSurah.nameArabic,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.14f),
                                        selectedLabelColor = noorColors.goldPrimary,
                                        selectedLeadingIconColor = noorColors.goldPrimary
                                    ),
                                    modifier = Modifier.testTag("quick_fav_surah_${favSurah.id}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_search_field"),
                    placeholder = {
                        Text(
                            strings.quranSearchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = strings.quranSearchPlaceholder, tint = noorColors.goldPrimary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Clear, contentDescription = strings.close)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = noorColors.goldPrimary,
                        unfocusedBorderColor = noorColors.glassBorder,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }

            // Discovery Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(QuranFilterMode.entries, key = { it.name }) { mode ->
                            val selected = activeFilter == mode
                            val label = if (mode == QuranFilterMode.FAVORITES && favoriteSurahIds.isNotEmpty()) {
                                "${mode.localizedLabel(strings)} (${favoriteSurahIds.size})"
                            } else {
                                mode.localizedLabel(strings)
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { activeFilter = mode },
                                label = {
                                    Text(text = label, style = MaterialTheme.typography.labelMedium)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                    selectedLabelColor = noorColors.goldPrimary
                                ),
                                modifier = Modifier.testTag("quran_filter_${mode.name.lowercase()}")
                            )
                        }
                    }

                    AnimatedVisibility(visible = activeFilter == QuranFilterMode.BY_JUZ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items((1..30).toList(), key = { it }) { juz ->
                                    val selected = selectedJuz == juz
                                    val juzNumText = if (strings.language == AppLanguage.AR) {
                                        QuranSearchHelper.toArabicIndicDigits(juz)
                                    } else {
                                        juz.toString()
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedJuz = juz },
                                        label = {
                                            Text(
                                                text = "${strings.juzWord} $juzNumText",
                                                style = MaterialTheme.typography.labelSmall.tabularNumerals()
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.18f),
                                            selectedLabelColor = noorColors.goldPrimary
                                        ),
                                        modifier = Modifier.testTag("juz_chip_$juz")
                                    )
                                }
                            }
                            val (juzStartSurahId, juzStartAyah) = remember(selectedJuz) {
                                QuranSearchHelper.juzStartLocation(selectedJuz)
                            }
                            val juzStartSurah = remember(juzStartSurahId, surahs) {
                                surahs.firstOrNull { it.id == juzStartSurahId }
                            }
                            if (juzStartSurah != null) {
                                SanctuaryCard(
                                    highlighted = true,
                                    onClick = { onOpenSurah(juzStartSurahId, juzStartAyah) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_juz_start_button")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val labelText = if (strings.language == AppLanguage.AR) {
                                            "بدء القراءة من أول الجزء ${QuranSearchHelper.toArabicIndicDigits(selectedJuz)}: ${juzStartSurah.nameArabic} (آية ${QuranSearchHelper.toArabicIndicDigits(juzStartAyah)})"
                                        } else {
                                            "Start ${strings.juzWord} $selectedJuz: ${juzStartSurah.nameArabic} (${strings.ayahWord} $juzStartAyah)"
                                        }
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                            color = noorColors.goldPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                            contentDescription = strings.startReadingLabel,
                                            tint = noorColors.goldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Direct Matching Ayah Jump Results
            if (matchingAyahs.isNotEmpty()) {
                item {
                    val badgeTitle = if (strings.language == AppLanguage.AR) {
                        "نتائج الآيات المطابقة (${matchingAyahs.size})"
                    } else {
                        "Matching Ayahs (${matchingAyahs.size})"
                    }
                    LuminousPillBadge(
                        text = badgeTitle,
                        icon = Icons.Rounded.Search
                    )
                }
                items(matchingAyahs, key = { "match_${it.surah.id}_${it.ayah.numberInSurah}" }) { match ->
                    SanctuaryCard(
                        onClick = { onOpenSurah(match.surah.id, match.ayah.numberInSurah) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_ayah_match_${match.surah.id}_${match.ayah.numberInSurah}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${match.surah.nameArabic} • ${strings.ayahWord} ${match.ayah.numberInSurah}",
                                style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                                color = noorColors.goldPrimary
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = match.ayah.arabicText,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                                    color = noorColors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            if (filteredSurahs.isEmpty()) {
                item {
                    val emptyMsg = if (activeFilter == QuranFilterMode.FAVORITES) {
                        if (strings.language == AppLanguage.AR) {
                            "لم تضف سوراً للمفضلة بعد. اضغط على نجمة أي سورة لإضافتها هنا."
                        } else {
                            "No favorite Surahs yet. Tap the star icon on any Surah to add it here."
                        }
                    } else {
                        strings.quranEmptySearch
                    }
                    EditorialEmptyState(
                        title = emptyMsg,
                        icon = Icons.Rounded.SearchOff
                    )
                }
            } else {
                items(
                    items = filteredSurahs,
                    key = { it.id },
                    contentType = { "surah_row" }
                ) { surah ->
                    val isFavoriteSurah = favoriteSurahIds.contains(surah.id)
                    val surahStartJuz = remember(surah.id) {
                        QuranSearchHelper.lookupJuzForAyah(surah.id, 1)
                    }
                    SanctuaryCard(
                        highlighted = isFavoriteSurah,
                        onClick = {
                            val resumeAyah = if (surah.id == lastReadSurahId) lastReadAyahNumber else null
                            onOpenSurah(surah.id, resumeAyah)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("surah_card_${surah.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SurahNumberMedallion(number = surah.id, useArabicDigits = strings.language == AppLanguage.AR)
                            Column(modifier = Modifier.weight(1f)) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = surah.nameArabic,
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                                        color = noorColors.textPrimary
                                    )
                                }
                                Text(
                                    text = "${strings.juzWord} $surahStartJuz • ${surah.subtitleArabic}",
                                    style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                    color = noorColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                LuminousPillBadge(
                                    text = surah.revelationTypeArabic,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = noorColors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${surah.ayahCount} ${strings.ayahWord}",
                                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                                    color = noorColors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onToggleFavoriteSurah(surah.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("favorite_surah_${surah.id}")
                            ) {
                                Icon(
                                    imageVector = if (isFavoriteSurah) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = strings.quranFilterFavorites,
                                    tint = if (isFavoriteSurah) noorColors.goldPrimary else noorColors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(104.dp)) }
        }

        AnasqorStickyCollapsedBar(
            title = strings.quranHubTitle,
            visible = isHeaderCollapsed,
            modifier = Modifier.align(Alignment.TopCenter),
            trailingContent = {
                IconButton(
                    onClick = {
                        SmartHapticEngine.triggerUiTick(context)
                        showBookmarksSheet = true
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmarks,
                        contentDescription = strings.bookmarkLabel,
                        tint = noorColors.goldPrimary
                    )
                }
            }
        )
    }

    if (showBookmarksSheet) {
        BookmarkedAyahsBottomSheet(
            surahs = surahs,
            bookmarkedAyahKeys = bookmarkedAyahKeys,
            onSelectBookmark = { sId, aNum -> onOpenSurah(sId, aNum) },
            onRemoveBookmark = onToggleBookmarkAyah,
            onDismiss = { showBookmarksSheet = false }
        )
    }
}

@Composable
private fun SurahNumberMedallion(number: Int, useArabicDigits: Boolean) {
    val noorColors = LocalNoorColors.current
    Box(
        modifier = Modifier.size(44.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = size.minDimension * 0.66f
            val tl = Offset((size.width - s) / 2f, (size.height - s) / 2f)
            rotate(0f, pivot = center) {
                drawRect(
                    color = noorColors.goldPrimary.copy(alpha = 0.45f),
                    topLeft = tl,
                    size = Size(s, s),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
            rotate(45f, pivot = center) {
                drawRect(
                    color = noorColors.goldPrimary.copy(alpha = 0.45f),
                    topLeft = tl,
                    size = Size(s, s),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
        Text(
            text = if (useArabicDigits) QuranSearchHelper.toArabicIndicDigits(number) else number.toString(),
            style = MaterialTheme.typography.labelLarge.tabularNumerals(),
            color = noorColors.goldPrimary,
            fontWeight = FontWeight.Bold
        )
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
    val strings = LocalAppStrings.current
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
                text = if (strings.language == AppLanguage.AR) "اختيار القارئ والمفضلة" else "Select Reciter",
                style = MaterialTheme.typography.headlineMedium,
                color = noorColors.textPrimary
            )
            Text(
                text = if (strings.language == AppLanguage.AR) {
                    "اضغط على النجمة لحفظ قرائك المفضلين للوصول السريع."
                } else {
                    "Star your favorite reciters for quick access."
                },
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
                items(sortedReciters, key = { it.id }) { reciter ->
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
                                        LuminousPillBadge(
                                            text = if (strings.language == AppLanguage.AR) "المختار" else "Selected"
                                        )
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
                                    contentDescription = strings.quranFilterFavorites,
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
