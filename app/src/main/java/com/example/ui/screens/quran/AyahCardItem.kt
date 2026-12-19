package com.example.ui.screens.quran

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.QuranSearchHelper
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

@Composable
internal fun AyahCardItem(
    surah: Surah,
    ayah: Ayah,
    quranFontSizeSp: Float,
    isBookmarked: Boolean,
    isTafsirLoading: Boolean,
    recitationState: RecitationState,
    hideWordsForHifzTest: Boolean,
    isRevealed: Boolean,
    onRevealHifzAyah: () -> Unit,
    onMarkAyahRead: (Int) -> Unit,
    onOpenTafsir: (Int) -> Unit,
    onToggleBookmarkAyah: (Int) -> Unit,
    onCopyAyah: (Ayah) -> Unit,
    onOpenShareCard: (Ayah) -> Unit,
    onUpdateHifzLoop: (Boolean, Int, Int, Int, Int) -> Unit,
    onShowTransientFeedback: (String) -> Unit,
    onPlayOrToggleAyah: (Surah, Int) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    val isPlayingThis = recitationState.surahId == surah.id &&
        recitationState.ayahNumber == ayah.numberInSurah &&
        recitationState.status != AudioPlaybackStatus.IDLE

    val prevAyahJuz = if (ayah.numberInSurah > 1) {
        QuranSearchHelper.lookupJuzForAyah(surah.id, ayah.numberInSurah - 1)
    } else null
    val ayahJuz = QuranSearchHelper.lookupJuzForAyah(surah.id, ayah.numberInSurah)
    val isJuzBoundary = prevAyahJuz != null && ayahJuz != prevAyahJuz

    val hifz = recitationState.hifzLoop
    val isInHifzRange = hifz.enabled && ayah.numberInSurah in hifz.startAyah..hifz.endAyah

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
                            onRevealHifzAyah()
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
                        onOpenTafsir(ayah.numberInSurah)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tafsir_button_${ayah.numberInSurah}")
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
                    onClick = { onCopyAyah(ayah) },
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
                    onClick = { onOpenShareCard(ayah) },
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
                        onShowTransientFeedback("$newStart – $newEnd")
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

@Composable
internal fun SurahFooterNavigationRow(
    currentSurahId: Int,
    allSurahs: List<Surah>,
    onOpenSurah: (Int, Int?) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val prevSurah = allSurahs.firstOrNull { it.id == currentSurahId - 1 }
    val nextSurah = allSurahs.firstOrNull { it.id == currentSurahId + 1 }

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
                border = BorderStroke(0.75.dp, noorColors.quietBorder),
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
