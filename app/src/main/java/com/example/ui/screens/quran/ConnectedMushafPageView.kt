package com.example.ui.screens.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.engine.SmartHapticEngine
import com.example.domain.model.AudioPlaybackStatus
import com.example.domain.model.Ayah
import com.example.domain.model.RecitationState
import com.example.domain.model.Surah
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.quranVerseTextStyle
import com.example.ui.theme.tabularNumerals

@Composable
internal fun ConnectedMushafChunkCard(
    surah: Surah,
    chunkIdx: Int,
    chunkAyahs: List<Ayah>,
    quranFontSizeSp: Float,
    selectedMushafAyahNumber: Int?,
    bookmarkedAyahKeys: Set<String>,
    recitationState: RecitationState,
    hideWordsForHifzTest: Boolean,
    revealedHifzAyahs: Map<Int, Boolean>,
    onRevealHifzAyah: (Int) -> Unit,
    onSelectMushafAyah: (Int) -> Unit,
    onMarkAyahRead: (Int) -> Unit,
    onUpdateChunkOffsets: (Int, Map<Int, Int>) -> Unit,
    onUpdateChunkLayout: (Int, TextLayoutResult) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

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
                                onRevealHifzAyah(ayah.numberInSurah)
                            }
                            onSelectMushafAyah(ayah.numberInSurah)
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
            onUpdateChunkOffsets(chunkIdx, recordedOffsets.toMap())
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = annotatedMushaf,
                style = quranVerseTextStyle(quranFontSizeSp),
                textAlign = TextAlign.Start,
                onTextLayout = { layout -> onUpdateChunkLayout(chunkIdx, layout) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun MushafSelectedAyahBar(
    surah: Surah,
    ayah: Ayah,
    isBookmarked: Boolean,
    recitationState: RecitationState,
    onPlayOrToggleAyah: (Int) -> Unit,
    onOpenTafsir: (Int) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onCopyAyah: (Ayah) -> Unit,
    onOpenShareCard: (Ayah) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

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
                    onClick = { onPlayOrToggleAyah(ayah.numberInSurah) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = if (isSelectedPlaying) strings.pauseLabel else strings.playLabel,
                        color = noorColors.goldPrimary
                    )
                }
                TextButton(
                    onClick = { onOpenTafsir(ayah.numberInSurah) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(strings.tafsirLabel, color = noorColors.textPrimary)
                }
                IconButton(
                    onClick = { onToggleBookmark(ayah.numberInSurah) },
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
                    onClick = { onCopyAyah(ayah) },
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
                    onClick = { onOpenShareCard(ayah) },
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
