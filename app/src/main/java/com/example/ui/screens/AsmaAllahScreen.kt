package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.AsmaAllahEntry
import com.example.data.local.AsmaCategory
import com.example.data.local.CuratedAsmaAllahCatalog
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.ShareCardPayload
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.EditorialEmptyState
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.ShareCardDesignerSheet
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsmaAllahScreen(
    favoriteIds: Set<Int>,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    showHeader: Boolean = true
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AsmaCategory.ALL) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var inspectedName by remember { mutableStateOf<AsmaAllahEntry?>(null) }
    var sharePayload by remember { mutableStateOf<ShareCardPayload?>(null) }

    val filteredNames = remember(searchQuery, selectedCategory, onlyFavorites, favoriteIds) {
        val q = searchQuery.trim()
        CuratedAsmaAllahCatalog.allNames.filter { entry ->
            val matchesCat = selectedCategory == AsmaCategory.ALL || entry.category == selectedCategory
            val matchesFav = !onlyFavorites || favoriteIds.contains(entry.id)
            val matchesQuery = q.isEmpty() ||
                entry.nameArabic.contains(q) ||
                entry.meaningArabic.contains(q)
            matchesCat && matchesFav && matchesQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .then(if (showHeader) Modifier.statusBarsPadding() else Modifier),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = if (showHeader) 16.dp else 4.dp,
                end = 20.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showHeader) {
                item {
                    ArabicSectionHeader(
                        title = if (isAr) "أسماء الله الحسنى" else "99 Names of Allah",
                        subtitle = if (isAr) "٩٩ اسماً بمعانيها الميسرة، أدلتها، والمناجاة بها" else "Meanings, Quranic evidence, and personal supplications",
                        trailing = {
                            AmbientSoundControlPill(
                                soundState = ambientSoundState,
                                onToggleMute = onToggleAmbientMute,
                                compact = true
                            )
                        }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("asma_search_field"),
                    placeholder = { Text(strings.asmaSearchPlaceholder, style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = noorColors.textSecondary) },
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

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = onlyFavorites,
                            onClick = { onlyFavorites = !onlyFavorites },
                            label = { Text(strings.knowledgeSavedChip, style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (onlyFavorites) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = strings.knowledgeSavedChip,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("asma_favorites_filter")
                        )
                    }
                    items(AsmaCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = if (isAr) cat.labelArabic else cat.englishLabel(),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("asma_category_${cat.name}")
                        )
                    }
                }
            }

            if (filteredNames.isEmpty()) {
                item {
                    EditorialEmptyState(title = strings.asmaEmptySearch)
                }
            } else {
                val rows = filteredNames.chunked(2)
                items(rows, key = { row -> row.first().id }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { entry ->
                            val isFav = favoriteIds.contains(entry.id)
                            SanctuaryCard(
                                highlighted = isFav,
                                onClick = { inspectedName = entry },
                                cornerRadius = 16.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("asma_card_${entry.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LuminousPillBadge(text = "${entry.id}")
                                    IconButton(
                                        onClick = { onToggleFavorite(entry.id) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("asma_fav_${entry.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = strings.bookmarkLabel,
                                            tint = if (isFav) noorColors.goldPrimary else noorColors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = entry.nameArabic,
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
                                            color = noorColors.goldPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = entry.meaningArabic,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = noorColors.textSecondary,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    inspectedName?.let { entry ->
        val isFav = favoriteIds.contains(entry.id)
        ModalBottomSheet(
            onDismissRequest = { inspectedName = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val catText = if (isAr) entry.category.labelArabic else entry.category.englishLabel()
                    LuminousPillBadge(text = "${entry.id} • $catText")
                    IconButton(
                        onClick = { onToggleFavorite(entry.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = strings.bookmarkLabel,
                            tint = if (isFav) noorColors.goldPrimary else noorColors.textSecondary
                        )
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = entry.nameArabic,
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = AmiriFontFamily),
                            color = noorColors.goldPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = entry.meaningArabic,
                            style = MaterialTheme.typography.bodyLarge,
                            color = noorColors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(0.75.dp, noorColors.glassBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "الدليل: ${entry.evidenceArabic}",
                                    style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                    color = noorColors.goldPrimary
                                )
                                Text(
                                    text = "المناجاة: ${entry.duaArabic}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = noorColors.textPrimary
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        sharePayload = ShareCardPayload(
                            categoryLabel = "من أسماء الله الحسنى • ${entry.nameArabic}",
                            mainTextArabic = entry.duaArabic,
                            attributionArabic = entry.evidenceArabic,
                            reflectionHint = entry.meaningArabic
                        )
                        inspectedName = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("asma_share_card_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isAr) "تصميم بطاقة دعوية ومشاركتها" else "Design & Share Card",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    sharePayload?.let { payload ->
        ShareCardDesignerSheet(
            payload = payload,
            onDismiss = { sharePayload = null }
        )
    }
}

private fun AsmaCategory.englishLabel(): String = when (this) {
    AsmaCategory.ALL -> "All"
    AsmaCategory.MERCY -> "Mercy & Grace"
    AsmaCategory.MAJESTY -> "Majesty & Sovereignty"
    AsmaCategory.WISDOM -> "Knowledge & Wisdom"
    AsmaCategory.PROVISION -> "Provision & Generosity"
    AsmaCategory.FORGIVENESS -> "Forgiveness & Pardoning"
}
