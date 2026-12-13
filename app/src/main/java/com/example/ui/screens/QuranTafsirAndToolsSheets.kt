package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.Ayah
import com.example.domain.model.Surah
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.EditorialErrorState
import com.example.ui.components.EditorialLoadingState
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.quranVerseTextStyle
import com.example.ui.theme.tabularNumerals
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranTafsirBottomSheet(
    surah: Surah,
    ayah: Ayah,
    isBookmarked: Boolean,
    isTafsirLoading: Boolean,
    tafsirLoadError: String?,
    onRetryTafsir: () -> Unit,
    onSelectAyahNumber: (Int) -> Unit,
    onToggleBookmark: () -> Unit,
    onCopyAyah: () -> Unit,
    onShareAyahCard: () -> Unit,
    onSaveReflection: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val juzNumber = remember(surah.id, ayah.numberInSurah) {
        QuranSearchHelper.lookupJuzForAyah(surah.id, ayah.numberInSurah)
    }

    var showReflectionInput by remember(ayah.numberInSurah) { mutableStateOf(false) }
    var reflectionDraft by remember(ayah.numberInSurah) { mutableStateOf("") }
    var reflectionSaved by remember(ayah.numberInSurah) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (ayah.numberInSurah > 1) onSelectAyahNumber(ayah.numberInSurah - 1)
                    },
                    enabled = ayah.numberInSurah > 1,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tafsir_prev_ayah")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.ayahWord,
                        tint = if (ayah.numberInSurah > 1) noorColors.goldPrimary else noorColors.textSecondary.copy(alpha = 0.35f)
                    )
                }

                LuminousPillBadge(
                    text = "${surah.nameArabic} • ${strings.ayahWord} ${ayah.numberInSurah} • ${strings.juzWord} $juzNumber"
                )

                IconButton(
                    onClick = {
                        if (ayah.numberInSurah < surah.ayahCount) onSelectAyahNumber(ayah.numberInSurah + 1)
                    },
                    enabled = ayah.numberInSurah < surah.ayahCount,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tafsir_next_ayah")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = strings.ayahWord,
                        tint = if (ayah.numberInSurah < surah.ayahCount) noorColors.goldPrimary else noorColors.textSecondary.copy(alpha = 0.35f)
                    )
                }
            }

            // Ayah Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(0.75.dp, noorColors.goldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "${ayah.arabicText} ﴿${QuranSearchHelper.toArabicIndicDigits(ayah.numberInSurah)}﴾",
                            style = quranVerseTextStyle(22f),
                            color = noorColors.goldPrimary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tafsir_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = strings.bookmarkLabel,
                                tint = if (isBookmarked) noorColors.goldPrimary else noorColors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = onCopyAyah,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tafsir_copy_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.copyLabel,
                                tint = noorColors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = onShareAyahCard,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tafsir_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.shareLabel,
                                tint = noorColors.goldPrimary
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = { showReflectionInput = !showReflectionInput },
                            modifier = Modifier.testTag("tafsir_journal_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = noorColors.goldPrimary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.newReflectionButton,
                                color = noorColors.goldPrimary
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showReflectionInput) {
                SanctuaryCard(
                    highlighted = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (strings.language == AppLanguage.AR) "تدوين خاطرة في دفتر الأثر" else "Add Note to Journal",
                            style = MaterialTheme.typography.titleSmall,
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = reflectionDraft,
                            onValueChange = {
                                reflectionDraft = it
                                reflectionSaved = false
                            },
                            placeholder = {
                                Text(
                                    if (strings.language == AppLanguage.AR) {
                                        "اكتب ما فتح الله به على قلبك من هذه الآية…"
                                    } else {
                                        "Write your reflection on this Ayah…"
                                    }
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = noorColors.goldPrimary,
                                unfocusedBorderColor = noorColors.glassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tafsir_reflection_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (reflectionSaved) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = noorColors.goldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (strings.language == AppLanguage.AR) "حُفظت الخاطرة" else "Saved",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.goldPrimary
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }
                            Button(
                                onClick = {
                                    if (reflectionDraft.isNotBlank()) {
                                        onSaveReflection(reflectionDraft)
                                        reflectionDraft = ""
                                        reflectionSaved = true
                                    }
                                },
                                enabled = reflectionDraft.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = noorColors.goldPrimary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("tafsir_save_reflection_btn")
                            ) {
                                Text(strings.save)
                            }
                        }
                    }
                }
            }

            // Tafsir Body
            if (!ayah.tafsirText.isNullOrBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = ayah.tafsirText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = noorColors.textPrimary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (isTafsirLoading) {
                EditorialLoadingState(message = strings.tafsirLoadingText)
            } else {
                EditorialErrorState(
                    title = strings.tafsirLabel,
                    message = tafsirLoadError ?: strings.tafsirErrorFallback,
                    onRetry = onRetryTafsir
                )
            }

            ayah.tafsirFootnotes?.takeIf { it.isNotBlank() }?.let { footnotes ->
                HorizontalDivider(color = noorColors.subtleDivider)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = footnotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            ayah.tafsirSource?.takeIf { it.isNotBlank() }?.let { source ->
                Text(
                    text = source,
                    style = MaterialTheme.typography.labelMedium,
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
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "المصدر الرسمي — QuranEnc.com"
                    } else {
                        "Official Source — QuranEnc.com"
                    },
                    color = noorColors.goldPrimary
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JumpToAyahBottomSheet(
    surah: Surah,
    currentAyahNumber: Int,
    onJumpToAyah: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    var sliderAyah by remember(currentAyahNumber) {
        mutableFloatStateOf(currentAyahNumber.coerceIn(1, surah.ayahCount).toFloat())
    }
    val previewNum = sliderAyah.roundToInt().coerceIn(1, surah.ayahCount)

    val milestoneNumbers = remember(surah.ayahCount) {
        if (surah.ayahCount <= 12) {
            (1..surah.ayahCount).toList()
        } else {
            val step = (surah.ayahCount / 8).coerceAtLeast(5)
            buildList {
                add(1)
                var n = step
                while (n < surah.ayahCount) {
                    add(n)
                    n += step
                }
                add(surah.ayahCount)
            }.distinct()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (strings.language == AppLanguage.AR) "انتقال سريع في ${surah.nameArabic}" else "Jump in ${surah.nameArabic}",
                style = MaterialTheme.typography.headlineMedium,
                color = noorColors.textPrimary
            )
            Text(
                text = if (strings.language == AppLanguage.AR) {
                    "اختر رقم الآية للانتقال المباشر (١ – ${surah.ayahCount})"
                } else {
                    "Choose Ayah number (1 – ${surah.ayahCount})"
                },
                style = MaterialTheme.typography.bodyMedium.tabularNumerals(),
                color = noorColors.textSecondary
            )

            if (surah.ayahCount > 1) {
                SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.ayahWord} $previewNum • ${strings.juzWord} ${QuranSearchHelper.lookupJuzForAyah(surah.id, previewNum)}",
                            style = MaterialTheme.typography.titleSmall.tabularNumerals(),
                            color = noorColors.goldPrimary
                        )
                        Button(
                            onClick = {
                                onJumpToAyah(previewNum)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = noorColors.goldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("jump_slider_confirm")
                        ) {
                            Text(if (strings.language == AppLanguage.AR) "انتقال" else "Go")
                        }
                    }
                    Slider(
                        value = sliderAyah,
                        onValueChange = { sliderAyah = it },
                        valueRange = 1f..surah.ayahCount.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = noorColors.goldPrimary,
                            activeTrackColor = noorColors.goldPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(milestoneNumbers) { num ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (num == currentAyahNumber) {
                            noorColors.goldPrimary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        border = BorderStroke(0.75.dp, noorColors.glassBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onJumpToAyah(num)
                                onDismiss()
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${strings.ayahWord} $num",
                                style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                color = if (num == currentAyahNumber) MaterialTheme.colorScheme.onPrimary else noorColors.textPrimary
                            )
                        }
                    }
                }
            }

            val gridItems = remember(surah.ayahCount) { (1..surah.ayahCount).toList() }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 56.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(gridItems, key = { it }) { num ->
                    val isCurrent = num == currentAyahNumber
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) noorColors.goldPrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(
                            0.75.dp,
                            if (isCurrent) noorColors.goldPrimary else noorColors.glassBorder
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onJumpToAyah(num)
                                onDismiss()
                            }
                            .testTag("jump_grid_ayah_$num")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = num.toString(),
                                style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                color = if (isCurrent) noorColors.goldPrimary else noorColors.textPrimary,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkedAyahsBottomSheet(
    surahs: List<Surah>,
    bookmarkedAyahKeys: Set<String>,
    onSelectBookmark: (surahId: Int, ayahNumber: Int) -> Unit,
    onRemoveBookmark: (surahId: Int, ayahNumber: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val resolvedEntries = remember(surahs, bookmarkedAyahKeys) {
        val surahMap = surahs.associateBy { it.id }
        bookmarkedAyahKeys.mapNotNull { key ->
            val parts = key.split(':')
            val sId = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val aNum = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            val surah = surahMap[sId] ?: return@mapNotNull null
            val ayah = surah.ayahs.firstOrNull { it.numberInSurah == aNum } ?: return@mapNotNull null
            Triple(surah, ayah, key)
        }.sortedWith(compareBy({ it.first.id }, { it.second.numberInSurah }))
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
            val title = if (strings.language == AppLanguage.AR) {
                "الآيات المحفوظة (${resolvedEntries.size})"
            } else {
                "Bookmarked Ayahs (${resolvedEntries.size})"
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.tabularNumerals(),
                color = noorColors.textPrimary
            )
            if (resolvedEntries.isEmpty()) {
                EditorialEmptyState(
                    title = if (strings.language == AppLanguage.AR) "لم تحفظ أي آية بعد" else "No bookmarked Ayahs yet",
                    subtitle = if (strings.language == AppLanguage.AR) {
                        "اضغط على أيقونة العلامة المرجعية في أي آية لإضافتها هنا."
                    } else {
                        "Tap the bookmark icon on any Ayah to save it here."
                    },
                    icon = Icons.Rounded.Bookmarks
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(resolvedEntries, key = { it.third }) { (surah, ayah, _) ->
                        SanctuaryCard(
                            onClick = {
                                onSelectBookmark(surah.id, ayah.numberInSurah)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${surah.nameArabic} • ${strings.ayahWord} ${ayah.numberInSurah}",
                                        style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                        color = noorColors.goldPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = ayah.arabicText,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                                            color = noorColors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveBookmark(surah.id, ayah.numberInSurah) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.close,
                                        tint = noorColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
