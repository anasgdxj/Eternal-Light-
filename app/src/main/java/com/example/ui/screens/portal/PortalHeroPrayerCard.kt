package com.example.ui.screens.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.PrayerSchedule
import com.example.ui.components.LuminousPillBadge
import com.example.ui.icons.NoorIcons
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LiquidGlassBackdropBox
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorDesignTokens
import com.example.ui.theme.tabularNumerals

/**
 * Tier-1 Hero Liquid Glass Card: The singular focal surface of the Home Portal.
 * Displays greeting, city pill, featured Ayah calligraphy, live prayer countdown, and horizon arc.
 */
@Composable
fun PortalHeroPrayerCard(
    greeting: String,
    prayerSchedule: PrayerSchedule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val heroInteraction = remember { MutableInteractionSource() }

    LiquidGlassBackdropBox(
        isDark = noorColors.isSacredNight,
        baseSurface = MaterialTheme.colorScheme.surface,
        accentColor = noorColors.goldPrimary,
        shape = RoundedCornerShape(NoorDesignTokens.Radii.HeroCard),
        borderWidth = NoorDesignTokens.Stroke.Standard,
        elevation = NoorDesignTokens.Elevation.HeroGlass,
        highlighted = true,
        enableHoverLift = true,
        interactionSource = heroInteraction,
        restBlurRadius = NoorDesignTokens.Glass.RestBlurRadius,
        hoverBlurRadius = NoorDesignTokens.Glass.HoverBlurRadius,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = heroInteraction,
                indication = androidx.compose.material3.ripple(color = noorColors.goldPrimary),
                onClick = onClick
            )
            .testTag("portal_next_prayer_card")
    ) {
        Column(modifier = Modifier.padding(NoorDesignTokens.Spacing.Xl)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LuminousPillBadge(
                    text = greeting,
                    icon = Icons.Rounded.Spa
                )
                LuminousPillBadge(
                    text = strings.cityName(prayerSchedule.city),
                    icon = NoorIcons.QiblaCompass,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = noorColors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                    color = noorColors.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        val nextPrayerName = prayerSchedule.nextPrayer?.key?.let { strings.prayerName(it) }.orEmpty()
                        Text(
                            text = "${strings.nextPrayerLabel}: $nextPrayerName",
                            style = MaterialTheme.typography.labelLarge,
                            color = noorColors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = prayerSchedule.countdownText,
                        style = MaterialTheme.typography.displaySmall.tabularNumerals(),
                        color = noorColors.goldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(0.75.dp, noorColors.quietBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.adhanTimeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = noorColors.textSecondary
                        )
                        Text(
                            text = prayerSchedule.nextPrayer?.formattedTime ?: "--:--",
                            style = MaterialTheme.typography.titleMedium.tabularNumerals(),
                            color = noorColors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(NoorDesignTokens.Spacing.SectionGap))
            PortalMiniHorizonArc(progress = prayerSchedule.intervalProgress)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "${(prayerSchedule.intervalProgress.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.tabularNumerals(),
                    color = noorColors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun PortalMiniHorizonArc(progress: Float) {
    val noorColors = LocalNoorColors.current
    val gold = noorColors.goldPrimary
    val track = noorColors.subtleDivider

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val left = 8.dp.toPx()
        val right = size.width - 8.dp.toPx()
        val span = (right - left).coerceAtLeast(32f)
        val baseY = size.height - 6.dp.toPx()
        val clamped = progress.coerceIn(0.03f, 0.97f)

        var prev = Offset(left, baseY)
        val steps = 20
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = left + span * t
            val y = baseY - (4f * t * (1f - t)) * (size.height - 12.dp.toPx())
            val curr = Offset(x, y)
            drawLine(
                color = if (t <= clamped) gold else track,
                start = prev,
                end = curr,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            prev = curr
        }

        val orbX = left + span * clamped
        val orbY = baseY - (4f * clamped * (1f - clamped)) * (size.height - 12.dp.toPx())
        drawCircle(
            color = gold.copy(alpha = 0.25f),
            radius = 8.dp.toPx(),
            center = Offset(orbX, orbY)
        )
        drawCircle(
            color = gold,
            radius = 4.dp.toPx(),
            center = Offset(orbX, orbY)
        )
    }
}
