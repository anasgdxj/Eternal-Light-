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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.NoorQuietCard
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.SanctuaryIntentRoute
import com.example.ui.theme.LocalNoorAdaptive
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorDesignTokens
import com.example.ui.theme.tabularNumerals

/**
 * Unified adaptive Sanctuary Realms grid replacing duplicate capsule strips and stacked bento rows.
 * Renders 2 columns on phones/compact windows and 3 columns on expanded tablets/desktops.
 */
@Composable
fun PortalQuickAccessGrid(
    khatmahCompletedCount: Int,
    activeWirdDays: Int,
    completedWirdCount: Int,
    totalWirdCount: Int,
    dhikrLifetimeCount: Int,
    onSelectIntent: (SanctuaryIntentRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val adaptive = LocalNoorAdaptive.current

    val realms = remember {
        listOf(
            SanctuaryIntentRoute.ADHKAR,
            SanctuaryIntentRoute.BLUR_SHIELD,
            SanctuaryIntentRoute.QURAN,
            SanctuaryIntentRoute.KNOWLEDGE,
            SanctuaryIntentRoute.KHATMAH,
            SanctuaryIntentRoute.FLOATING_ATHKAR,
            SanctuaryIntentRoute.ASMA,
            SanctuaryIntentRoute.MIHRAB,
            SanctuaryIntentRoute.LUNAR,
            SanctuaryIntentRoute.JOURNAL
        )
    }

    val columns = adaptive.gridColumns.coerceIn(2, 3)
    val rows = remember(realms, columns) { realms.chunked(columns) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(NoorDesignTokens.Spacing.CardGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.realmsSectionTitle,
                style = MaterialTheme.typography.titleMedium,
                color = noorColors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            LuminousPillBadge(
                text = "${realms.size}",
                containerColor = noorColors.goldPrimary.copy(alpha = 0.12f),
                contentColor = noorColors.goldPrimary
            )
        }

        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NoorDesignTokens.Spacing.CardGap)
            ) {
                rowItems.forEach { intent ->
                    val badgeHint = when (intent) {
                        SanctuaryIntentRoute.KHATMAH -> "$khatmahCompletedCount/30"
                        SanctuaryIntentRoute.JOURNAL -> "$completedWirdCount/$totalWirdCount"
                        else -> null
                    }
                    val subtitle = if (intent == SanctuaryIntentRoute.JOURNAL) {
                        buildString {
                            append("${strings.streakLabel}: $activeWirdDays ${strings.dayUnit}")
                            if (dhikrLifetimeCount > 0) {
                                append(" • $dhikrLifetimeCount")
                            }
                        }
                    } else {
                        intent.localizedSubtitle(strings)
                    }
                    val accent = if (intent == SanctuaryIntentRoute.BLUR_SHIELD || intent == SanctuaryIntentRoute.MIHRAB) {
                        noorColors.emeraldAccent
                    } else {
                        noorColors.goldPrimary
                    }

                    NoorQuietCard(
                        onClick = { onSelectIntent(intent) },
                        cornerRadius = NoorDesignTokens.Radii.RealmTile,
                        contentPadding = NoorDesignTokens.Spacing.SectionGap,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 104.dp)
                            .testTag("intent_card_${intent.route}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.13f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = intent.icon,
                                        contentDescription = intent.localizedTitle(strings),
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (badgeHint != null) {
                                LuminousPillBadge(
                                    text = badgeHint,
                                    containerColor = accent.copy(alpha = 0.12f),
                                    contentColor = accent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = intent.localizedTitle(strings),
                            style = MaterialTheme.typography.titleSmall,
                            color = noorColors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.tabularNumerals(),
                            color = noorColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
