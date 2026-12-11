package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import com.example.ui.icons.NoorIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AsmaAllahEntry
import com.example.data.local.CuratedAsmaAllahCatalog
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.DhikrCategory
import com.example.domain.model.DhikrPreset
import com.example.domain.model.KnowledgeEntry
import com.example.domain.model.Surah
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors

sealed interface PortalSearchResultItem {
    val key: String
    val titleArabic: String
    val subtitleArabic: String
    val categoryBadge: String
    val icon: ImageVector

    data class SurahResult(val surah: Surah) : PortalSearchResultItem {
        override val key = "surah_${surah.id}"
        override val titleArabic = surah.nameArabic
        override val subtitleArabic = "${surah.revelationTypeArabic} • ${surah.ayahCount} آية"
        override val categoryBadge = "سورة"
        override val icon = NoorIcons.MushafOpen
    }

    data class AyahResult(val surah: Surah, val ayahNumber: Int, val textArabic: String) : PortalSearchResultItem {
        override val key = "ayah_${surah.id}_$ayahNumber"
        override val titleArabic = "${surah.nameArabic} • آية ${QuranSearchHelper.toArabicIndicDigits(ayahNumber)}"
        override val subtitleArabic = textArabic
        override val categoryBadge = "آية"
        override val icon = NoorIcons.MushafOpen
    }

    data class DhikrResult(val preset: DhikrPreset) : PortalSearchResultItem {
        override val key = "dhikr_${preset.id}"
        override val titleArabic = preset.textArabic
        override val subtitleArabic = preset.virtueArabic
        override val categoryBadge = preset.category.titleArabic
        override val icon = NoorIcons.TasbihRosary
    }

    data class KnowledgeResult(val entry: KnowledgeEntry) : PortalSearchResultItem {
        override val key = "knowledge_${entry.id}"
        override val titleArabic = entry.titleArabic
        override val subtitleArabic = entry.sourceArabic
        override val categoryBadge = entry.category.titleArabic
        override val icon = NoorIcons.KnowledgeLantern
    }

    data class AsmaResult(val entry: AsmaAllahEntry) : PortalSearchResultItem {
        override val key = "asma_${entry.id}"
        override val titleArabic = entry.nameArabic
        override val subtitleArabic = entry.meaningArabic
        override val categoryBadge = "أسماء الله"
        override val icon = NoorIcons.AsmaStar
    }
}

@Composable
fun PortalQuickSearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    surahs: List<Surah>,
    onOpenSurahAyah: (surahId: Int, ayahNumber: Int) -> Unit,
    onOpenDhikrPreset: (DhikrPreset) -> Unit,
    onOpenKnowledgeSearch: (String) -> Unit,
    onOpenAsmaAllah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val normalizedQuery = remember(query) {
        QuranSearchHelper.normalizeArabicForSearch(query, expandSuperscriptAlef = true)
    }

    val results = remember(normalizedQuery, query, surahs) {
        if (normalizedQuery.isBlank() && query.trim().none { it.isDigit() }) {
            emptyList()
        } else {
            val trimmed = query.trim()
            val numberMatch = trimmed.toIntOrNull()

            val surahMatches = surahs.filter { surah ->
                (numberMatch != null && surah.id == numberMatch) ||
                    (normalizedQuery.isNotBlank() &&
                        QuranSearchHelper.matchesArabicQuery(surah.nameArabic, normalizedQuery))
            }.take(4).map { PortalSearchResultItem.SurahResult(it) }

            val ayahMatches = if (normalizedQuery.length >= 3 && surahMatches.size < 4) {
                buildList {
                    for (surah in surahs) {
                        for (ayah in surah.ayahs) {
                            if (QuranSearchHelper.matchesArabicQuery(ayah.arabicText, normalizedQuery)) {
                                add(
                                    PortalSearchResultItem.AyahResult(
                                        surah = surah,
                                        ayahNumber = ayah.numberInSurah,
                                        textArabic = ayah.arabicText
                                    )
                                )
                                if (size >= 3) break
                            }
                        }
                        if (size >= 3) break
                    }
                }
            } else {
                emptyList()
            }

            val dhikrMatches = if (normalizedQuery.isNotBlank()) {
                CuratedIslamicRepository.dhikrPresets.filter { preset ->
                    QuranSearchHelper.matchesArabicQuery(preset.textArabic, normalizedQuery) ||
                        QuranSearchHelper.matchesArabicQuery(preset.virtueArabic, normalizedQuery)
                }.take(3).map { PortalSearchResultItem.DhikrResult(it) }
            } else {
                emptyList()
            }

            val knowledgeMatches = if (normalizedQuery.isNotBlank()) {
                CuratedIslamicRepository.knowledgeEntries.filter { entry ->
                    QuranSearchHelper.matchesArabicQuery(entry.titleArabic, normalizedQuery) ||
                        QuranSearchHelper.matchesArabicQuery(entry.bodyArabic, normalizedQuery)
                }.take(2).map { PortalSearchResultItem.KnowledgeResult(it) }
            } else {
                emptyList()
            }

            val asmaMatches = if (normalizedQuery.isNotBlank()) {
                CuratedAsmaAllahCatalog.allNames.filter { asma ->
                    QuranSearchHelper.matchesArabicQuery(asma.nameArabic, normalizedQuery) ||
                        QuranSearchHelper.matchesArabicQuery(asma.meaningArabic, normalizedQuery)
                }.take(2).map { PortalSearchResultItem.AsmaResult(it) }
            } else {
                emptyList()
            }

            surahMatches + ayahMatches + dhikrMatches + asmaMatches + knowledgeMatches
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            shape = CircleShape,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.portal_search_content_desc),
                    tint = noorColors.goldPrimary
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("portal_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.portal_search_clear_content_desc),
                            tint = noorColors.textSecondary
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    text = stringResource(R.string.portal_search_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = noorColors.glassSurface,
                unfocusedContainerColor = noorColors.glassSurface,
                focusedBorderColor = noorColors.goldPrimary,
                unfocusedBorderColor = noorColors.glassBorder,
                focusedTextColor = noorColors.textPrimary,
                unfocusedTextColor = noorColors.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("portal_quick_search_input")
        )

        AnimatedVisibility(visible = query.isNotBlank()) {
            SanctuaryCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_quick_search_results")
            ) {
                if (results.isEmpty()) {
                    Text(
                        text = stringResource(R.string.portal_search_no_results, query.trim()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = noorColors.textSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        results.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        when (item) {
                                            is PortalSearchResultItem.SurahResult ->
                                                onOpenSurahAyah(item.surah.id, 1)
                                            is PortalSearchResultItem.AyahResult ->
                                                onOpenSurahAyah(item.surah.id, item.ayahNumber)
                                            is PortalSearchResultItem.DhikrResult ->
                                                onOpenDhikrPreset(item.preset)
                                            is PortalSearchResultItem.KnowledgeResult ->
                                                onOpenKnowledgeSearch(query.trim())
                                            is PortalSearchResultItem.AsmaResult ->
                                                onOpenAsmaAllah()
                                        }
                                        onQueryChange("")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .testTag("portal_search_result_${item.key}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = noorColors.goldPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = noorColors.goldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.titleArabic,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (item is PortalSearchResultItem.SurahResult || item is PortalSearchResultItem.AsmaResult) {
                                                AmiriFontFamily
                                            } else {
                                                MaterialTheme.typography.titleSmall.fontFamily
                                            }
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitleArabic,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = noorColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                LuminousPillBadge(
                                    text = item.categoryBadge,
                                    containerColor = noorColors.emeraldAccent.copy(alpha = 0.14f),
                                    contentColor = noorColors.emeraldAccent
                                )
                            }
                            if (index < results.lastIndex) {
                                HorizontalDivider(color = noorColors.subtleDivider)
                            }
                        }
                    }
                }
            }
        }
    }
}
