package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.HijriDayEntry
import com.example.domain.engine.HijriLunarEngine
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.RemindersBadgeButton
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import kotlin.math.abs
import androidx.compose.ui.res.stringResource
import com.example.R

@Composable
fun LunarCalendarScreen(
    activeRemindersCount: Int,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onOpenReminders: () -> Unit,
    hasSunnahFastingReminder: Boolean = false,
    onScheduleSunnahFastingReminder: (() -> Unit)? = null,
    showHeader: Boolean = true
) {
    val noorColors = LocalNoorColors.current
    val snapshot = remember { HijriLunarEngine.computeSnapshot() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .let { if (showHeader) it.statusBarsPadding() else it },
            contentPadding = PaddingValues(
                horizontal = if (showHeader) 20.dp else 0.dp,
                vertical = if (showHeader) 16.dp else 4.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showHeader) {
                item {
                    ArabicSectionHeader(
                        title = stringResource(R.string.lunar_title),
                        subtitle = stringResource(R.string.lunar_subtitle),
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
                                RemindersBadgeButton(
                                    activeCount = activeRemindersCount,
                                    onClick = onOpenReminders
                                )
                            }
                        }
                    )
                }
            }

            // Moon Phase Sanctuary Hero
            item {
                SanctuaryCard(
                    highlighted = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lunar_hero_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LuminousPillBadge(
                            text = snapshot.formattedHijriArabic,
                            icon = Icons.Rounded.NightsStay
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        BreathingMoonPhaseCanvas(
                            phaseFraction = snapshot.phaseFraction,
                            modifier = Modifier
                                .size(190.dp)
                                .testTag("lunar_moon_canvas")
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = snapshot.phaseKind.labelArabic,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = AmiriFontFamily),
                            color = noorColors.goldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.lunar_illumination, snapshot.illuminationPercent, snapshot.phaseKind.reflectionArabic),
                            style = MaterialTheme.typography.bodyMedium,
                            color = noorColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Blessed Days & Sunnah Fasting Highlights
            item {
                SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = noorColors.emeraldAccent
                        )
                        Text(
                            text = stringResource(R.string.lunar_month_blessings),
                            style = MaterialTheme.typography.titleLarge,
                            color = noorColors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        snapshot.upcomingVirtuousHighlights.forEach { tip ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = noorColors.emeraldSoftContainer.copy(alpha = 0.5f),
                                border = BorderStroke(0.75.dp, noorColors.emeraldAccent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "• $tip",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = noorColors.textPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    if (onScheduleSunnahFastingReminder != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onScheduleSunnahFastingReminder,
                            enabled = !hasSunnahFastingReminder,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (hasSunnahFastingReminder) noorColors.emeraldAccent else noorColors.goldPrimary.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("lunar_fasting_reminder_button")
                        ) {
                            Icon(
                                imageVector = if (hasSunnahFastingReminder) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.NotificationsActive
                                },
                                contentDescription = null,
                                tint = if (hasSunnahFastingReminder) noorColors.emeraldAccent else noorColors.goldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hasSunnahFastingReminder) {
                                    stringResource(R.string.lunar_sunnah_reminder_enabled)
                                } else {
                                    stringResource(R.string.lunar_sunnah_reminder_enable)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasSunnahFastingReminder) noorColors.emeraldAccent else noorColors.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenReminders,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = noorColors.goldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("lunar_schedule_reminder_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.lunar_reminder), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Interactive 30-Day Hijri Month Grid
            item {
                SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.lunar_month, snapshot.hijriMonthNameArabic, snapshot.hijriYear),
                        style = MaterialTheme.typography.titleLarge,
                        color = noorColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDot(color = noorColors.goldPrimary, label = stringResource(R.string.lunar_today))
                        LegendDot(color = noorColors.emeraldAccent, label = stringResource(R.string.lunar_white_days))
                        LegendDot(color = noorColors.goldSoft, label = stringResource(R.string.lunar_monday_thursday))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val rows = remember(snapshot.monthGrid) { snapshot.monthGrid.chunked(6) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowEntries ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowEntries.forEach { entry ->
                                    HijriDayCell(
                                        entry = entry,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(108.dp)) }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val noorColors = LocalNoorColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = noorColors.textSecondary
        )
    }
}

@Composable
private fun HijriDayCell(entry: HijriDayEntry, modifier: Modifier = Modifier) {
    val noorColors = LocalNoorColors.current
    val bgColor = when {
        entry.isToday -> noorColors.goldPrimary
        entry.isWhiteDay -> noorColors.emeraldAccent.copy(alpha = 0.22f)
        entry.isSunnahFastingDay -> noorColors.goldSoft.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.background.copy(alpha = 0.4f)
    }
    val borderColor = when {
        entry.isToday -> noorColors.goldPrimary
        entry.isWhiteDay -> noorColors.emeraldAccent.copy(alpha = 0.7f)
        entry.isSunnahFastingDay -> noorColors.goldSoft.copy(alpha = 0.45f)
        else -> noorColors.subtleDivider
    }
    val txtColor = when {
        entry.isToday -> MaterialTheme.colorScheme.onPrimary
        entry.isWhiteDay -> noorColors.emeraldAccent
        else -> noorColors.textPrimary
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (entry.isToday) 1.5.dp else 0.8.dp, borderColor),
        modifier = modifier
            .aspectRatio(1f)
            .testTag("hijri_day_${entry.hijriDay}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${entry.hijriDay}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (entry.isToday || entry.isWhiteDay) FontWeight.Bold else FontWeight.Medium,
                color = txtColor
            )
            if (entry.specialOccasionArabic != null) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (entry.isToday) MaterialTheme.colorScheme.onPrimary else noorColors.emeraldAccent)
                )
            } else if (entry.isSunnahFastingDay) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (entry.isToday) MaterialTheme.colorScheme.onPrimary else noorColors.goldSoft)
                )
            }
        }
    }
}

@Composable
private fun BreathingMoonPhaseCanvas(
    phaseFraction: Float,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val infinite = rememberInfiniteTransition(label = "moon_halo")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "moon_pulse"
    )
    val gold = noorColors.goldPrimary
    val goldSoft = noorColors.goldSoft
    val darkShadow = MaterialTheme.colorScheme.background

    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.34f
        // Outer luminous aura
        drawCircle(
            brush = Brush.radialGradient(
                listOf(goldSoft.copy(alpha = 0.32f), Color.Transparent),
                center = center,
                radius = r * 1.55f * pulse
            ),
            radius = r * 1.55f * pulse
        )

        // Moon dark base disc
        drawCircle(
            color = darkShadow.copy(alpha = 0.85f),
            radius = r,
            center = center
        )

        // Exact lunar illumination silhouette via geometric Path difference
        val moonDisc = Path().apply {
            addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
        }
        // At phaseFraction=0.5 (full moon), shadow is completely off the disc
        val distanceFromFull = (abs(phaseFraction - 0.5f) * 2f).coerceIn(0f, 1f)
        val fullness = 1f - distanceFromFull
        val dir = if (phaseFraction < 0.5f) -1f else 1f
        val shadowOffsetX = dir * (r * 2.05f * fullness)
        val shadowPath = Path().apply {
            addOval(
                Rect(
                    center.x - r + shadowOffsetX,
                    center.y - r,
                    center.x + r + shadowOffsetX,
                    center.y + r
                )
            )
        }
        val litPath = Path.combine(PathOperation.Difference, moonDisc, shadowPath)
        drawPath(
            path = litPath,
            brush = Brush.radialGradient(
                listOf(goldSoft, gold),
                center = center,
                radius = r
            )
        )

        // Subtle rim stroke
        drawCircle(
            color = gold.copy(alpha = 0.55f),
            radius = r,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}
