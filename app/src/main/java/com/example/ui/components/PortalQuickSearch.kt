package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.AsmaAllahEntry
import com.example.data.local.CuratedAsmaAllahCatalog
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.DhikrPreset
import com.example.domain.model.KnowledgeEntry
import com.example.domain.model.Surah
import com.example.ui.icons.NoorIcons
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.AppStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

sealed interface PortalSearchResultItem {
    val key: String
    val titleArabic: String
    val subtitleArabic: String
    val categoryBadge: String
    val icon: ImageVector

    fun localizedBadge(strings: AppStrings): String
    fun localizedSubtitle(strings: AppStrings): String

    data class SurahResult(val surah: Surah) : PortalSearchResultItem {
        override val key = "surah_${surah.id}"
        override val titleArabic = surah.nameArabic
        override val subtitleArabic = "${surah.revelationTypeArabic} • ${surah.ayahCount} آية"
        override val categoryBadge = "سورة"
        override val icon = NoorIcons.MushafOpen

        override fun localizedBadge(strings: AppStrings): String =
            if (strings.language == AppLanguage.AR) "سورة" else "Surah"

        override fun localizedSubtitle(strings: AppStrings): String =
            if (strings.language == AppLanguage.AR) {
                subtitleArabic
            } else {
                "${surah.revelationTypeArabic} • ${surah.ayahCount} ${strings.ayahWord}"
            }
    }

    data class AyahResult(val surah: Surah, val ayahNumber: Int, val textArabic: String) : PortalSearchResultItem {
        override val key = "ayah_${surah.id}_$ayahNumber"
        override val titleArabic = "${surah.nameArabic} • آية ${QuranSearchHelper.toArabicIndicDigits(ayahNumber)}"
        override val subtitleArabic = textArabic
        override val categoryBadge = "آية"
        override val icon = NoorIcons.MushafOpen

        override fun localizedBadge(strings: AppStrings): String =
            if (strings.language == AppLanguage.AR) "آية" else "Ayah"

        override fun localizedSubtitle(strings: AppStrings): String = subtitleArabic
    }

    data class DhikrResult(val preset: DhikrPreset) : PortalSearchResultItem {
        override val key = "dhikr_${preset.id}"
        override val titleArabic = preset.textArabic
        override val subtitleArabic = preset.virtueArabic
        override val categoryBadge = preset.category.titleArabic
        override val icon = NoorIcons.TasbihRosary

        override fun localizedBadge(strings: AppStrings): String =
            strings.dhikrCategoryLabel(preset.category)

        override fun localizedSubtitle(strings: AppStrings): String = subtitleArabic
    }

    data class KnowledgeResult(val entry: KnowledgeEntry) : PortalSearchResultItem {
        override val key = "knowledge_${entry.id}"
        override val titleArabic = entry.titleArabic
        override val subtitleArabic = entry.sourceArabic
        override val categoryBadge = entry.category.titleArabic
        override val icon = NoorIcons.KnowledgeLantern

        override fun localizedBadge(strings: AppStrings): String =
            strings.knowledgeCategoryLabel(entry.category)

        override fun localizedSubtitle(strings: AppStrings): String = subtitleArabic
    }

    data class AsmaResult(val entry: AsmaAllahEntry) : PortalSearchResultItem {
        override val key = "asma_${entry.id}"
        override val titleArabic = entry.nameArabic
        override val subtitleArabic = entry.meaningArabic
        override val categoryBadge = "أسماء الله"
        override val icon = NoorIcons.AsmaStar

        override fun localizedBadge(strings: AppStrings): String =
            if (strings.language == AppLanguage.AR) "أسماء الله" else "99 Names"

        override fun localizedSubtitle(strings: AppStrings): String = subtitleArabic
    }
}

@OptIn(ExperimentalHazeApi::class)
@Composable
fun PortalQuickSearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    surahs: List<Surah>,
    onOpenSurahAyah: (surahId: Int, ayahNumber: Int) -> Unit,
    onOpenDhikrPreset: (DhikrPreset) -> Unit,
    onOpenKnowledgeSearch: (String) -> Unit,
    onOpenAsmaAllah: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val searchGlassStyle = remember(noorColors.isSacredNight) {
        GlassStyle.regular.then {
            tint(
                if (noorColors.isSacredNight) {
                    androidx.compose.ui.graphics.Color(0xA61A1D23)
                } else {
                    androidx.compose.ui.graphics.Color(0xAFFFFFFF)
                }
            )
            specularIntensity(0.64f)
            ambientResponse(0.46f)
            shape(RoundedCornerShape(16.dp))
        }
    }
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
            shape = RoundedCornerShape(16.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.searchPlaceholderPortal,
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
                            contentDescription = strings.close,
                            tint = noorColors.textSecondary
                        )
                    }
                }
            },
            placeholder = {
                Text(
                    text = strings.searchPlaceholderPortal,
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (hazeState != null) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = if (hazeState != null) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surface,
                focusedBorderColor = noorColors.goldPrimary,
                unfocusedBorderColor = noorColors.glassBorder,
                focusedTextColor = noorColors.textPrimary,
                unfocusedTextColor = noorColors.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    hazeState?.let {
                        Modifier.hazeGlass(
                            input = HazeInput.Sources(state = it),
                            style = searchGlassStyle
                        )
                    } ?: Modifier
                )
                .testTag("portal_quick_search_input")
        )

        AnimatedVisibility(visible = query.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_quick_search_results")
            ) {
                if (results.isEmpty()) {
                    EditorialEmptyState(
                        title = strings.quranEmptySearch,
                        subtitle = query.trim(),
                        icon = Icons.Rounded.SearchOff
                    )
                } else {
                    GroupedSettingsCard {
                        results.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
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
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("portal_search_result_${item.key}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = noorColors.goldPrimary.copy(alpha = 0.12f),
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
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Text(
                                        text = item.localizedSubtitle(strings),
                                        style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                                        color = noorColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                LuminousPillBadge(
                                    text = item.localizedBadge(strings),
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = noorColors.textSecondary
                                )
                            }
                            if (index < results.lastIndex) {
                                GroupedHairlineDivider(insetStart = 60.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
