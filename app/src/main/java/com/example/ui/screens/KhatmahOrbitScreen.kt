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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CuratedKhatmahCatalog
import com.example.domain.engine.AmbientSoundState
import com.example.ui.components.AmbientSoundControlPill
import com.example.ui.components.ArabicSectionHeader
import com.example.ui.components.LuminousPillBadge
import com.example.ui.components.SanctuaryCard
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import androidx.compose.ui.res.stringResource
import com.example.R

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
                        title = stringResource(R.string.khatmah_title),
                        subtitle = stringResource(R.string.khatmah_subtitle),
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
                                text = stringResource(R.string.khatmah_parts, completedCount),
                                icon = Icons.Rounded.AutoAwesome
                            )
                            Text(
                                text = if (completedCount == 30) stringResource(R.string.khatmah_complete) else stringResource(R.string.khatmah_daily, dailyPages),
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.emeraldAccent,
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
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // Plan Duration Selector
            item {
                Text(
                    text = stringResource(R.string.khatmah_plan),
                    style = MaterialTheme.typography.titleLarge,
                    color = noorColors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CuratedKhatmahCatalog.planOptions, key = { it.days }) { plan ->
                        FilterChip(
                            selected = targetDays == plan.days,
                            onClick = { onSelectTargetDays(plan.days) },
                            label = {
                                Text(plan.labelArabic, style = MaterialTheme.typography.labelLarge)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = noorColors.goldPrimary.copy(alpha = 0.22f),
                                selectedLabelColor = noorColors.goldPrimary
                            ),
                            modifier = Modifier.testTag("khatmah_plan_${plan.days}")
                        )
                    }
                }
                val activePlan = CuratedKhatmahCatalog.planOptions.firstOrNull { it.days == targetDays }
                activePlan?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it.descriptionArabic,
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
                            LuminousPillBadge(text = stringResource(R.string.khatmah_juz, focusedJuz.number))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.khatmah_part_title, focusedJuz.titleArabic),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = AmiriFontFamily),
                                color = noorColors.goldPrimary
                            )
                            Text(
                                text = stringResource(R.string.khatmah_pages, focusedJuz.startSurahArabic, focusedJuz.pageCount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = noorColors.textSecondary
                            )
                        }

                        IconButton(
                            onClick = { onToggleJuz(focusedJuz.number) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("khatmah_toggle_focused_juz")
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = stringResource(if (isDone) R.string.khatmah_done_cd else R.string.khatmah_mark_cd),
                                tint = if (isDone) noorColors.emeraldAccent else noorColors.goldPrimary,
                                modifier = Modifier.size(32.dp)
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
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDone) noorColors.emeraldAccent else noorColors.goldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("khatmah_mark_done_button")
                        ) {
                            Text(
                                text = if (isDone) stringResource(R.string.khatmah_undo) else stringResource(R.string.khatmah_finish, focusedJuz.number),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (focusedJuz.linkedSurahId != null) {
                            Button(
                                onClick = { onOpenQuranSurah(focusedJuz.linkedSurahId) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = noorColors.glassSurface,
                                    contentColor = noorColors.goldPrimary
                                ),
                                border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.khatmah_read), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Quick 30-Juz Orb Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.khatmah_all),
                        style = MaterialTheme.typography.titleMedium,
                        color = noorColors.textPrimary
                    )
                    if (completedCount > 0) {
                        TextButton(
                            onClick = onResetKhatmah,
                            modifier = Modifier.testTag("khatmah_reset_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.khatmah_reset), style = MaterialTheme.typography.labelMedium)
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
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isCompleted -> noorColors.emeraldAccent.copy(alpha = 0.22f)
                                isFocused -> noorColors.goldPrimary.copy(alpha = 0.20f)
                                else -> noorColors.glassSurface
                            },
                            border = BorderStroke(
                                width = if (isFocused) 1.5.dp else 0.8.dp,
                                color = when {
                                    isFocused -> noorColors.goldPrimary
                                    isCompleted -> noorColors.emeraldAccent.copy(alpha = 0.65f)
                                    else -> noorColors.glassBorder
                                }
                            ),
                            modifier = Modifier
                                .size(width = 56.dp, height = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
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
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCompleted) noorColors.emeraldAccent else noorColors.textPrimary
                                )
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
    val emerald = noorColors.emeraldAccent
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

        // 3 Concentric Orbital Rings
        listOf(0.38f, 0.68f, 0.98f).forEach { factor ->
            drawCircle(
                color = track,
                radius = maxR * factor,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Center Core Sanctuary Light
        drawCircle(
            brush = Brush.radialGradient(
                listOf(gold.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(cx, cy),
                radius = maxR * 0.34f
            ),
            radius = maxR * 0.34f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = goldSoft,
            radius = 7.dp.toPx(),
            center = Offset(cx, cy)
        )

        // Draw 30 Juz Star Orbs
        for (juz in 1..30) {
            val pos = computeOrbitNodePosition(juz, cx, cy, maxR, driftDeg)
            val isCompleted = completedJuz.contains(juz)
            val isFocused = juz == focusedJuz

            if (isCompleted) {
                drawLine(
                    color = emerald.copy(alpha = 0.22f),
                    start = Offset(cx, cy),
                    end = pos,
                    strokeWidth = 1.1.dp.toPx()
                )
            }
            if (isFocused) {
                drawCircle(
                    color = gold.copy(alpha = 0.34f),
                    radius = 12.dp.toPx(),
                    center = pos
                )
            }
            drawCircle(
                color = when {
                    isCompleted -> emerald
                    isFocused -> gold
                    else -> track.copy(alpha = 0.85f)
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
