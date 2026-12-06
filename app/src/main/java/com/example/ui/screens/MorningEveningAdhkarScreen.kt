package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedIslamicRepository
import com.example.domain.model.DhikrCategory
import com.example.domain.model.DhikrPreset
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors

@Composable
fun MorningEveningAdhkarScreen() {
    val noorColors = LocalNoorColors.current
    var selectedCategory by rememberSaveable { mutableStateOf(DhikrCategory.MORNING) }
    val adhkar = remember(selectedCategory) {
        CuratedIslamicRepository.dhikrPresetsForCategory(selectedCategory)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ArabicSectionHeader(
                    title = "أَذْكَارُ الصَّبَاحِ وَالْمَسَاءِ",
                    subtitle = "أذكار مأثورة تقرؤها بهدوء وتدبّر"
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = noorColors.emeraldSoftContainer.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, noorColors.emeraldAccent.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = noorColors.emeraldAccent
                        )
                        Text(
                            text = "اختر أذكار الصباح أو المساء لعرض النصوص وعدد مرات التكرار والمصادر",
                            style = MaterialTheme.typography.bodyMedium,
                            color = noorColors.textPrimary
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == DhikrCategory.MORNING,
                        onClick = { selectedCategory = DhikrCategory.MORNING },
                        label = { Text("أذكار الصباح") },
                        modifier = Modifier.weight(1f).testTag("morning_adhkar_tab"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = noorColors.emeraldAccent.copy(alpha = 0.16f),
                            selectedLabelColor = noorColors.emeraldAccent
                        )
                    )
                    FilterChip(
                        selected = selectedCategory == DhikrCategory.EVENING,
                        onClick = { selectedCategory = DhikrCategory.EVENING },
                        label = { Text("أذكار المساء") },
                        modifier = Modifier.weight(1f).testTag("evening_adhkar_tab"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = noorColors.emeraldAccent.copy(alpha = 0.16f),
                            selectedLabelColor = noorColors.emeraldAccent
                        )
                    )
                }
            }

            item {
                Text(
                    text = if (selectedCategory == DhikrCategory.MORNING) "أذكار الصباح" else "أذكار المساء",
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().testTag("adhkar_section_title")
                )
                Text(
                    text = "${adhkar.size} أذكار للقراءة",
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }

            items(adhkar, key = { it.id }) { preset ->
                AdhkarReadingCard(preset = preset)
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }
}

@Composable
private fun AdhkarReadingCard(preset: DhikrPreset) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reading_adhkar_${preset.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "الذكر",
                style = MaterialTheme.typography.labelMedium,
                color = noorColors.textSecondary
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = noorColors.goldPrimary.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "يُقرأ ${preset.defaultTarget} ${if (preset.defaultTarget == 1) "مرة" else "مرات"}",
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = noorColors.goldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = preset.textArabic,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
            color = noorColors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = preset.virtueArabic,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = noorColors.textSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(0.7.dp, noorColors.subtleDivider)
        ) {
            Text(
                text = "المصدر: ${preset.sourceArabic}",
                modifier = Modifier.padding(11.dp),
                style = MaterialTheme.typography.labelMedium,
                color = noorColors.emeraldAccent
            )
        }
    }
}
