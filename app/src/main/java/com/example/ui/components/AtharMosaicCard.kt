package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.tabularNumerals
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom 30-cell 8-pointed Islamic Star Geometric Mosaic ("فسيفساء الأثر النورانية")
 * visualizing Khatmah completion, active consistency streak, and saved reflections as glowing art.
 */
@Composable
fun AtharMosaicCard(
    completedJuz: Set<Int>,
    activeDaysCount: Int,
    reflectionsCount: Int,
    onOpenKhatmah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val isAr = LocalAppStrings.current.language == AppLanguage.AR

    SanctuaryCard(
        onClick = onOpenKhatmah,
        cornerRadius = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("athar_luminous_mosaic_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAr) "فسيفساء الأثر النورانية" else "Luminous Athar Mosaic",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.textPrimary
                )
                Text(
                    text = if (isAr) {
                        "تُضيء نجمة لكل جزء من الختمة وتزدان بثباتك اليومي"
                    } else {
                        "Each 8-pointed star illuminates a completed Juz & your streak"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }
            LuminousPillBadge(
                text = if (isAr) "${completedJuz.size}/٣٠" else "${completedJuz.size}/30",
                containerColor = noorColors.goldPrimary.copy(alpha = 0.14f),
                contentColor = noorColors.goldPrimary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val gold = noorColors.goldPrimary
        val emerald = noorColors.emeraldAccent
        val dimTrack = noorColors.subtleDivider

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
        ) {
            val cols = 10
            val rows = 3
            val cellW = size.width / cols.toFloat()
            val cellH = size.height / rows.toFloat()
            val starRadius = (minOf(cellW, cellH) * 0.36f)

            for (idx in 0 until 30) {
                val juzNum = idx + 1
                val row = idx / cols
                val col = idx % cols
                val cx = cellW * (col + 0.5f)
                val cy = cellH * (row + 0.5f)
                val isLit = completedJuz.contains(juzNum)
                val isStreakGlow = !isLit && idx < activeDaysCount.coerceAtMost(10)

                val starPath = buildEightPointStarPath(cx, cy, starRadius, starRadius * 0.48f)
                when {
                    isLit -> {
                        drawCircle(
                            color = gold.copy(alpha = 0.18f),
                            radius = starRadius * 1.15f,
                            center = Offset(cx, cy)
                        )
                        drawPath(path = starPath, color = gold, style = Fill)
                    }
                    isStreakGlow -> {
                        drawPath(path = starPath, color = emerald.copy(alpha = 0.32f), style = Fill)
                        drawPath(
                            path = starPath,
                            color = emerald.copy(alpha = 0.72f),
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                    }
                    else -> {
                        drawPath(
                            path = starPath,
                            color = dimTrack,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isAr) {
                    "الأجزاء المضيئة: ${completedJuz.size} • الخواطر: $reflectionsCount"
                } else {
                    "Lit Juz: ${completedJuz.size} • Notes: $reflectionsCount"
                },
                style = MaterialTheme.typography.labelMedium.tabularNumerals(),
                color = noorColors.textSecondary
            )
            Text(
                text = if (isAr) "افتح مدار الختمة ←" else "Open Orbit →",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = noorColors.goldPrimary
            )
        }
    }
}

private fun buildEightPointStarPath(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float
): Path {
    val path = Path()
    val totalPoints = 16
    for (i in 0 until totalPoints) {
        val angleRad = Math.toRadians((i * 22.5) - 90.0)
        val r = if (i % 2 == 0) outerR else innerR
        val x = cx + (r * cos(angleRad)).toFloat()
        val y = cy + (r * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
