package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.ShareCardPayload
import com.example.domain.model.KnowledgeCategory
import com.example.domain.model.KnowledgeEntry
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorSegmentedTabs
import com.example.ui.components.SanctuaryCard
import com.example.ui.components.ShareCardDesignerSheet
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import java.util.Calendar

@Composable
fun KnowledgeHubScreen(
    selectedCategory: KnowledgeCategory,
    searchQuery: String,
    showOnlyBookmarked: Boolean,
    bookmarkedIds: Set<String>,
    favoriteAsmaIds: Set<Int> = emptySet(),
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onSelectCategory: (KnowledgeCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleBookmarkedFilter: () -> Unit,
    onToggleBookmark: (KnowledgeEntry) -> Unit,
    onToggleFavoriteAsma: (Int) -> Unit = {},
    initialTab: Int = 0
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 1)
    }

    val tabs = remember {
        listOf(
            stringResource(R.string.knowledge_tab_hadith) to Icons.AutoMirrored.Rounded.MenuBook,
            stringResource(R.string.knowledge_tab_asma) to Icons.Rounded.AutoAwesome
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ArabicSectionHeader(
                title = stringResource(R.string.knowledge_title),
                subtitle = stringResource(R.string.knowledge_subtitle),
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AmbientSoundControlPill(
                            soundState = ambientSoundState,
                            onToggleMute = onToggleAmbientMute,
                            compact = true
                        )
                        if (selectedTab == 0) {
                            FilterChip(
                                selected = showOnlyBookmarked,
                                onClick = onToggleBookmarkedFilter,
                                label = { Text(stringResource(R.string.knowledge_saved), style = MaterialTheme.typography.labelMedium) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (showOnlyBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = stringResource(R.string.knowledge_filter_saved),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("knowledge_saved_filter")
                            )
                        }
                    }
                }
            )

            NoorSegmentedTabs(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "knowledge_hub_tab"
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "knowledge_hub_content"
            ) { tab ->
                if (tab == 0) {
                    EditorialKnowledgeStream(
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        showOnlyBookmarked = showOnlyBookmarked,
                        bookmarkedIds = bookmarkedIds,
                        onSelectCategory = onSelectCategory,
                        onSearchChange = onSearchChange,
                        onToggleBookmark = onToggleBookmark
                    )
                } else {
                    AsmaAllahScreen(
                        favoriteIds = favoriteAsmaIds,
                        ambientSoundState = ambientSoundState,
                        onToggleAmbientMute = onToggleAmbientMute,
                        onToggleFavorite = onToggleFavoriteAsma,
                        showHeader = false
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialKnowledgeStream(
    selectedCategory: KnowledgeCategory,
    searchQuery: String,
    showOnlyBookmarked: Boolean,
    bookmarkedIds: Set<String>,
    onSelectCategory: (KnowledgeCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleBookmark: (KnowledgeEntry) -> Unit
) {
    val noorColors = LocalNoorColors.current
    var sharePayload by remember { mutableStateOf<ShareCardPayload?>(null) }
    val expandedCardIds = remember { mutableStateMapOf<String, Boolean>() }

    val dailyWisdom = remember {
        val list = CuratedIslamicRepository.knowledgeEntries
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        list[day % list.size]
    }

    val filteredEntries = remember(selectedCategory, searchQuery, showOnlyBookmarked, bookmarkedIds) {
        CuratedIslamicRepository.knowledgeEntries.filter { entry ->
            val matchesCat = selectedCategory == KnowledgeCategory.ALL || entry.category == selectedCategory
            val matchesSaved = !showOnlyBookmarked || bookmarkedIds.contains(entry.id)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                entry.titleArabic.contains(q) ||
                entry.bodyArabic.contains(q) ||
                entry.sourceArabic.contains(q)
            matchesCat && matchesSaved && matchesQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Daily Editorial Wisdom Spotlight
            if (searchQuery.isBlank() && !showOnlyBookmarked && selectedCategory == KnowledgeCategory.ALL) {
                item {
                    SanctuaryCard(
                        highlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LuminousPillBadge(
                                text = stringResource(R.string.knowledge_gift, dailyWisdom.category.titleArabic),
                                icon = Icons.Rounded.AutoAwesome
                            )
                            IconButton(
                                onClick = {
                                    sharePayload = ShareCardPayload(
                                        categoryLabel = "هدية اليوم • ${dailyWisdom.grade?.labelArabic ?: "علم موثق"}",
                                        mainTextArabic = dailyWisdom.bodyArabic,
                                        attributionArabic = dailyWisdom.sourceArabic,
                                        reflectionHint = dailyWisdom.narratorArabic
                                    )
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.knowledge_share_gift),
                                    tint = noorColors.goldPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = dailyWisdom.titleArabic,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            color = noorColors.goldPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dailyWisdom.bodyArabic,
                            style = MaterialTheme.typography.bodyLarge,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${dailyWisdom.sourceArabic}${dailyWisdom.grade?.let { " • ${it.labelArabic}" } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = noorColors.emeraldAccent
                        )
                    }
                }
            }

            // Scholarly Integrity Charter
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = noorColors.emeraldSoftContainer.copy(alpha = 0.65f),
                    border = BorderStroke(0.8.dp, noorColors.emeraldAccent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = stringResource(R.string.knowledge_verify),
                            tint = noorColors.emeraldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.scholarly_integrity_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.textPrimary
                        )
                    }
                }
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("knowledge_search_field"),
                    placeholder = { Text(stringResource(R.string.knowledge_search), style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.common_search)) },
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

            // Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(KnowledgeCategory.entries) { cat ->
                        FilterChip(
                            selected = cat == selectedCategory,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.titleArabic, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("knowledge_category_${cat.name}")
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.knowledge_no_results),
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.knowledge_try_again),
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    val isBookmarked = bookmarkedIds.contains(entry.id)
                    val isExpanded = expandedCardIds[entry.id] ?: false

                    SanctuaryCard(
                        highlighted = isBookmarked,
                        onClick = { expandedCardIds[entry.id] = !isExpanded },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("knowledge_card_${entry.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LuminousPillBadge(text = entry.category.titleArabic)
                                entry.grade?.let { grade ->
                                    LuminousPillBadge(
                                        text = grade.labelArabic,
                                        containerColor = noorColors.emeraldAccent.copy(alpha = 0.16f),
                                        contentColor = noorColors.emeraldAccent
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        sharePayload = ShareCardPayload(
                                            categoryLabel = "${entry.category.titleArabic} • ${entry.grade?.labelArabic ?: "علم موثق"}",
                                            mainTextArabic = entry.bodyArabic,
                                            attributionArabic = entry.sourceArabic,
                                            reflectionHint = entry.narratorArabic
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("share_knowledge_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.knowledge_share_card),
                                        tint = noorColors.emeraldAccent
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleBookmark(entry) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("bookmark_knowledge_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = stringResource(if (isBookmarked) R.string.knowledge_remove_saved else R.string.knowledge_save),
                                        tint = if (isBookmarked) noorColors.goldPrimary else noorColors.textSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = entry.titleArabic,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            color = noorColors.goldPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = entry.bodyArabic,
                            style = MaterialTheme.typography.bodyLarge,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.sourceArabic,
                                style = MaterialTheme.typography.labelMedium,
                                color = noorColors.emeraldAccent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = stringResource(if (isExpanded) R.string.knowledge_hide_details else R.string.knowledge_show_details),
                                tint = noorColors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                    border = BorderStroke(0.75.dp, noorColors.subtleDivider)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        entry.narratorArabic?.let { narrator ->
                                            Text(
                                                text = stringResource(R.string.knowledge_narrator, narrator),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = noorColors.textSecondary
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.knowledge_source, entry.sourceArabic),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = noorColors.emeraldAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.knowledge_reflection, entry.reflectionTipArabic),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = noorColors.textPrimary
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

    sharePayload?.let { payload ->
        ShareCardDesignerSheet(
            payload = payload,
            onDismiss = { sharePayload = null }
        )
    }
}
