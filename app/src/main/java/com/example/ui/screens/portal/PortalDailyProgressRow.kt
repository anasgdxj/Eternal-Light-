package com.example.ui.screens.portal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.QuranSearchHelper
import com.example.domain.model.Surah
import com.example.ui.components.NoorCircularProgressRing
import com.example.ui.components.NoorQuietCard
import com.example.ui.icons.NoorIcons
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorDesignTokens
import com.example.ui.theme.tabularNumerals

/**
 * Tier-2 Quiet Structural Row: Resume Quran + Daily Tasbih Progress.
 * Uses fixed minHeight constraints instead of IntrinsicSize.Max for smooth scrolling in LazyColumn.
 */
@Composable
fun PortalDailyProgressRow(
    lastSurah: Surah?,
    lastReadAyahNumber: Int,
    dhikrCurrentCount: Int,
    dhikrTargetCount: Int,
    completedWirdCount: Int,
    totalWirdCount: Int,
    onContinueQuran: () -> Unit,
    onOpenDhikr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current

    val surahAyahTotal = (lastSurah?.ayahCount ?: 7).coerceAtLeast(1)
    val quranProgress = (lastReadAyahNumber.toFloat() / surahAyahTotal.toFloat()).coerceIn(0f, 1f)
    val dhikrProgress = (dhikrCurrentCount.toFloat() / dhikrTargetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NoorDesignTokens.Spacing.Md)
    ) {
        NoorQuietCard(
            onClick = onContinueQuran,
            cornerRadius = NoorDesignTokens.Radii.QuietCard,
            contentPadding = NoorDesignTokens.Spacing.SectionGap,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 148.dp)
                .testTag("portal_resume_quran_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = noorColors.goldPrimary.copy(alpha = 0.14f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = NoorIcons.MushafOpen,
                            contentDescription = null,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                NoorCircularProgressRing(
                    progress = quranProgress,
                    size = 38.dp,
                    strokeWidth = 3.5.dp,
                    accentColor = noorColors.goldPrimary,
                    secondaryColor = noorColors.goldSoft
                ) {
                    val pctSuffix = if (strings.language == AppLanguage.AR) "٪" else "%"
                    Text(
                        text = "${(quranProgress * 100).toInt()}$pctSuffix",
                        style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                        color = noorColors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = lastSurah?.nameArabic ?: strings.mushafCardTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = lastSurah?.let {
                    val ayahNumText = if (strings.language == AppLanguage.AR) {
                        QuranSearchHelper.toArabicIndicDigits(lastReadAyahNumber)
                    } else {
                        lastReadAyahNumber.toString()
                    }
                    val juzNum = QuranSearchHelper.lookupJuzForAyah(it.id, lastReadAyahNumber)
                    "${strings.ayahWord} $ayahNumText • ${strings.juzWord} $juzNum"
                } ?: strings.startReadingLabel,
                style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                color = noorColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.continueReadingLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.goldPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        NoorQuietCard(
            onClick = onOpenDhikr,
            cornerRadius = NoorDesignTokens.Radii.QuietCard,
            contentPadding = NoorDesignTokens.Spacing.SectionGap,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 148.dp)
                .testTag("intent_card_dhikr")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = noorColors.emeraldAccent.copy(alpha = 0.14f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = NoorIcons.TasbihRosary,
                            contentDescription = null,
                            tint = noorColors.emeraldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                NoorCircularProgressRing(
                    progress = dhikrProgress,
                    size = 38.dp,
                    strokeWidth = 3.5.dp,
                    accentColor = noorColors.emeraldAccent,
                    secondaryColor = noorColors.goldSoft
                ) {
                    Text(
                        text = "$dhikrCurrentCount",
                        style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                        color = noorColors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.dhikrTabTasbih,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$dhikrCurrentCount / $dhikrTargetCount • $completedWirdCount/$totalWirdCount",
                style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                color = noorColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.tasbihNowLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.emeraldAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
