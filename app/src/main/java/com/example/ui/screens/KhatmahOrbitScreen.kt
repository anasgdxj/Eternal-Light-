package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedKhatmahCatalog
import com.example.domain.engine.AmbientSoundState
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KhatmahOrbitScreen(
    targetDays: Int,
    completedJuz: Set<Int>,
    ambientSoundState: AmbientSoundState,
    onToggleAmbientMute: () -> Unit,
    onSelectTargetDays: (Int) -> Unit,
    onToggleJuz: (Int) -> Unit,
    onResetKhatmah: () -> Unit,
    onOpenQuranSurah: (Int) -> Unit,
    showHeader: Boolean = true
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var focusedJuzNumber by remember {
        val nextIncomplete = (1..30).firstOrNull { !completedJuz.contains(it) } ?: 1
        mutableIntStateOf(nextIncomplete)
    }

    val focusedJuz = remember(focusedJuzNumber) {
        CuratedKhatmahCatalog.ajza.firstOrNull { it.number == focusedJuzNumber }
            ?: CuratedKhatmahCatalog.ajza.first()
    }
    val completedCount = completedJuz.size
    val progressFraction = (completedCount / 30f).coerceIn(0f, 1f)
    val dailyPages = remember(completedJuz, targetDays) {
        CuratedKhatmahCatalog.calculateDailyPagesRequired(completedJuz, targetDays)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (showHeader) {
                item {
                    ArabicSectionHeader(
                        title = strings.khatmahOrbitTitle,
                        subtitle = if (isAr) {
                            "خريطة نجمية للأجزاء الثلاثين وتتبع الورد اليومي"
                        } else {
                            "Track all 30 Juz and your daily reading pace"
                        },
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

            // Star Orbit Constellation Card
            item {
                SanctuaryCard(
                    highlighted = true,
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LuminousPillBadge(
                                text = if (isAr) "$completedCount / ٣٠ جزءاً" else "$completedCount / 30 Juz",
                                icon = Icons.Rounded.AutoAwesome
                            )
                            Text(
                                text = if (completedCount == 30) {
                                    if (isAr) "تمّت الختمة بحمد الله!" else "Khatmah Completed!"
                                } else {
                                    if (isAr) "الورد اليومي: $dailyPages صفحة" else "Daily goal: $dailyPages pages"
                                },
                                style = MaterialTheme.typography.labelLarge.tabularNumerals(),
                                color = if (completedCount == 30) noorColors.goldPrimary else noorColors.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        KhatmahConstellationCanvas(
                            completedJuz = completedJuz,
                            focusedJuz = focusedJuzNumber,
                            onSelectJuz = { number -> focusedJuzNumber = number },
                            modifier = Modifier
                                .size(280.dp)
                                .testTag("khatmah_orbit_canvas")
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = noorColors.goldPrimary,
                            trackColor = noorColors.subtleDivider,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // Plan Duration Selector
            item {
                Text(
                    text = strings.khatmahPlanTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CuratedKhatmahCatalog.planOptions, key = { it.days }) { plan ->
                        val chipText = if (isAr) plan.labelArabic else "${plan.days} Days"
                        FilterChip(
                            selected = targetDays == plan.days,
                            onClick = { onSelectTargetDays(plan.days) },
                            label = {
                                Text(chipText, style = MaterialTheme.typography.labelLarge.tabularNumerals())
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.16f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("khatmah_plan_${plan.days}")
                        )
                    }
                }
                val activePlan = CuratedKhatmahCatalog.planOptions.firstOrNull { it.days == targetDays }
                activePlan?.let { plan ->
                    Spacer(modifier = Modifier.height(4.dp))
                    val desc = if (isAr) plan.descriptionArabic else when (plan.days) {
                        7 -> "High pace (~4 Juz per day)"
                        15 -> "Half-month pace (2 Juz per day)"
                        30 -> "Classic monthly Khatmah (1 Juz per day)"
                        else -> "Unhurried contemplation (Half Juz per day)"
                    }
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = noorColors.textSecondary
                    )
                }
            }

            // Selected Juz Spotlight Detail Card
            item {
                val isDone = completedJuz.contains(focusedJuz.number)
                SanctuaryCard(
                    highlighted = isDone,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("khatmah_focused_juz_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LuminousPillBadge(text = "${strings.juzWord} ${focusedJuz.number}")
                            Spacer(modifier = Modifier.height(6.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = if (isAr) "جزء «${focusedJuz.titleArabic}»" else focusedJuz.titleArabic,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
                                    color = noorColors.goldPrimary
                                )
                                Text(
                                    text = if (isAr) {
                                        "${focusedJuz.startSurahArabic} • ${focusedJuz.pageCount} صفحة"
                                    } else {
                                        "${focusedJuz.startSurahArabic} • ${focusedJuz.pageCount} pages"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.tabularNumerals(),
                                    color = noorColors.textSecondary
                                )
                            }
                        }

                        IconButton(
                            onClick = { onToggleJuz(focusedJuz.number) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("khatmah_toggle_focused_juz")
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (isDone) "Completed" else "Mark completed",
                                tint = noorColors.goldPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onToggleJuz(focusedJuz.number) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant else noorColors.goldPrimary,
                                contentColor = if (isDone) noorColors.goldPrimary else MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("khatmah_mark_done_button")
                        ) {
                            Text(
                                text = if (isDone) {
                                    if (isAr) "مكتمل (اضغط للتراجع)" else "Completed (Tap to Undo)"
                                } else {
                                    if (isAr) "إتمام الجزء ${focusedJuz.number}" else "Complete Juz ${focusedJuz.number}"
                                },
                                style = MaterialTheme.typography.labelLarge.tabularNumerals()
                            )
                        }

                        if (focusedJuz.linkedSurahId != null) {
                            Button(
                                onClick = { onOpenQuranSurah(focusedJuz.linkedSurahId) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = noorColors.goldPrimary
                                ),
                                border = BorderStroke(0.75.dp, noorColors.goldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.khatmahReadNowButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Quick 30-Juz Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "الأجزاء الثلاثون (اضغط للاختيار أو الإتمام)" else "All 30 Juz (Tap to select or toggle)",
                        style = MaterialTheme.typography.titleMedium,
                        color = noorColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (completedCount > 0) {
                        TextButton(
                            onClick = onResetKhatmah,
                            modifier = Modifier.testTag("khatmah_reset_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = noorColors.goldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.reset, style = MaterialTheme.typography.labelMedium, color = noorColors.goldPrimary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CuratedKhatmahCatalog.ajza.forEach { juz ->
                        val isCompleted = completedJuz.contains(juz.number)
                        val isFocused = focusedJuzNumber == juz.number
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isCompleted -> noorColors.goldPrimary.copy(alpha = 0.16f)
                                isFocused -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isFocused) 1.25.dp else 0.75.dp,
                                color = when {
                                    isFocused -> noorColors.goldPrimary
                                    isCompleted -> noorColors.goldPrimary.copy(alpha = 0.45f)
                                    else -> noorColors.glassBorder
                                }
                            ),
                            modifier = Modifier
                                .size(width = 56.dp, height = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isFocused) {
                                        onToggleJuz(juz.number)
                                    } else {
                                        focusedJuzNumber = juz.number
                                    }
                                }
                                .testTag("khatmah_juz_tile_${juz.number}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "${juz.number}",
                                    style = MaterialTheme.typography.titleMedium.tabularNumerals(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCompleted || isFocused) noorColors.goldPrimary else noorColors.textPrimary
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = if (isCompleted) "✓" else juz.titleArabic.take(5),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = noorColors.textSecondary,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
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
private fun KhatmahConstellationCanvas(
    completedJuz: Set<Int>,
    focusedJuz: Int,
    onSelectJuz: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val infinite = rememberInfiniteTransition(label = "khatmah_orbit_spin")
    val driftDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(90_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "constellation_drift"
    )

    val gold = noorColors.goldPrimary
    val goldSoft = noorColors.goldSoft
    val track = noorColors.subtleDivider

    Canvas(
        modifier = modifier.pointerInput(completedJuz) {
            detectTapGestures { tap ->
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.width.coerceAtMost(size.height) * 0.45f
                var bestJuz = -1
                var bestDist = Float.MAX_VALUE
                for (j in 1..30) {
                    val pos = computeOrbitNodePosition(j, cx, cy, maxR, driftDeg)
                    val d = hypot(tap.x - pos.x, tap.y - pos.y)
                    if (d < bestDist && d < 28.dp.toPx()) {
                        bestDist = d
                        bestJuz = j
                    }
                }
                if (bestJuz in 1..30) {
                    onSelectJuz(bestJuz)
                }
            }
        }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.45f

        listOf(0.38f, 0.68f, 0.98f).forEach { factor ->
            drawCircle(
                color = track,
                radius = maxR * factor,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        drawCircle(
            color = gold.copy(alpha = 0.14f),
            radius = 18.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = gold,
            radius = 6.dp.toPx(),
            center = Offset(cx, cy)
        )

        for (juz in 1..30) {
            val pos = computeOrbitNodePosition(juz, cx, cy, maxR, driftDeg)
            val isCompleted = completedJuz.contains(juz)
            val isFocused = juz == focusedJuz

            if (isCompleted) {
                drawLine(
                    color = gold.copy(alpha = 0.25f),
                    start = Offset(cx, cy),
                    end = pos,
                    strokeWidth = 1.dp.toPx()
                )
            }
            if (isFocused) {
                drawCircle(
                    color = goldSoft.copy(alpha = 0.32f),
                    radius = 12.dp.toPx(),
                    center = pos
                )
            }
            drawCircle(
                color = when {
                    isCompleted -> gold
                    isFocused -> goldSoft
                    else -> track.copy(alpha = 0.9f)
                },
                radius = if (isFocused) 6.5.dp.toPx() else if (isCompleted) 5.dp.toPx() else 3.8.dp.toPx(),
                center = pos
            )
        }
    }
}

private fun computeOrbitNodePosition(
    juzNumber: Int,
    cx: Float,
    cy: Float,
    maxR: Float,
    driftDeg: Float
): Offset {
    val (ringRadius, idxInRing, ringCount, dir) = when {
        juzNumber <= 6 -> Quad(maxR * 0.38f, juzNumber - 1, 6, 1f)
        juzNumber <= 16 -> Quad(maxR * 0.68f, juzNumber - 7, 10, -0.7f)
        else -> Quad(maxR * 0.98f, juzNumber - 17, 14, 0.45f)
    }
    val angleDeg = -90f + (360f / ringCount) * idxInRing + driftDeg * dir
    val rad = angleDeg * (PI / 180.0)
    return Offset(
        x = cx + (ringRadius * cos(rad)).toFloat(),
        y = cy + (ringRadius * sin(rad)).toFloat()
    )
}

private data class Quad(val radius: Float, val index: Int, val count: Int, val speedDir: Float)
