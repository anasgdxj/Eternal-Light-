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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.model.KnowledgeCategory
import com.example.domain.model.KnowledgeEntry
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors

@Composable
fun KnowledgeHubScreen(
    selectedCategory: KnowledgeCategory,
    searchQuery: String,
    showOnlyBookmarked: Boolean,
    bookmarkedIds: Set<String>,
    onSelectCategory: (KnowledgeCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleBookmarkedFilter: () -> Unit,
    onToggleBookmark: (KnowledgeEntry) -> Unit
) {
    val noorColors = LocalNoorColors.current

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
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ArabicSectionHeader(
                    title = "مَنَارَةُ الْعِلْمِ",
                    subtitle = "أحاديث نبوية وهدايات موثقة بالراوي والمصدر ودرجة الصحة",
                    trailing = {
                        FilterChip(
                            selected = showOnlyBookmarked,
                            onClick = onToggleBookmarkedFilter,
                            label = { Text("المحفوظة", style = MaterialTheme.typography.labelMedium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (showOnlyBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "تصفية المحفوظة",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("knowledge_saved_filter")
                        )
                    }
                )
            }

            // Scholarly Integrity Charter Banner
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = noorColors.emeraldSoftContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, noorColors.emeraldAccent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "ميثاق التثبت العلمي",
                            tint = noorColors.emeraldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.scholarly_integrity_notice),
                            style = MaterialTheme.typography.bodyMedium,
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
                    placeholder = { Text("ابحث في الأحاديث أو المصادر...", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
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
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "لا توجد نصوص مطابقة لبحثك الحالي",
                                style = MaterialTheme.typography.titleMedium,
                                color = noorColors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "جرّب تغيير التصنيف أو مسح عبارة البحث",
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    val isBookmarked = bookmarkedIds.contains(entry.id)
                    SanctuaryCard(
                        highlighted = isBookmarked,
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
                            IconButton(
                                onClick = { onToggleBookmark(entry) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("bookmark_knowledge_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isBookmarked) "إزالة من المحفوظة" else "حفظ الفائدة",
                                    tint = if (isBookmarked) noorColors.goldPrimary else noorColors.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = entry.titleArabic,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily),
                            color = noorColors.goldPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = entry.bodyArabic,
                            style = MaterialTheme.typography.bodyLarge,
                            color = noorColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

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
                                        text = "الراوي: $narrator",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = noorColors.textSecondary
                                    )
                                }
                                Text(
                                    text = "المصدر والتخريج: ${entry.sourceArabic}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = noorColors.emeraldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ثمرة العمل: ${entry.reflectionTipArabic}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = noorColors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(104.dp)) }
        }
    }
}
