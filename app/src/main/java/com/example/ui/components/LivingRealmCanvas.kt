package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorSkyMood
import com.example.ui.theme.anasqorBackdropBlur

/**
 * Living Time-of-Day Sky Canvas that renders the active [NoorSkyMood] atmospheric horizon,
 * gently breathing solar/lunar celestial glow, and quiet nocturnal starlight points.
 */
@Composable
fun LivingRealmCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val bgColor = MaterialTheme.colorScheme.background

    val infinite = rememberInfiniteTransition(label = "living_sky_breath")
    val breath by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "horizon_breath"
    )

    val skyBrush = Brush.verticalGradient(
        colors = listOf(
            noorColors.skyTop,
            noorColors.skyHorizon,
            bgColor
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(skyBrush)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .anasqorBackdropBlur(radius = 22.dp)
        ) {
            val width = size.width
            val height = size.height

            val (primaryAnchor, secondaryAnchor) = when (noorColors.skyMood) {
                NoorSkyMood.FAJR_DAWN -> Offset(width * 0.85f, height * 0.22f) to Offset(width * 0.15f, height * 0.82f)
                NoorSkyMood.MORNING_LIGHT -> Offset(width * 0.78f, height * 0.12f) to Offset(width * 0.18f, height * 0.75f)
                NoorSkyMood.ASR_AMBER -> Offset(width * 0.22f, height * 0.26f) to Offset(width * 0.85f, height * 0.72f)
                NoorSkyMood.MAGHRIB_DUSK -> Offset(width * 0.50f, height * 0.88f) to Offset(width * 0.80f, height * 0.16f)
                NoorSkyMood.SACRED_NIGHT -> Offset(width * 0.82f, height * 0.14f) to Offset(width * 0.16f, height * 0.80f)
            }

            // Secondary emerald / dusk horizon aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(noorColors.emeraldAccent.copy(alpha = 0.14f), Color.Transparent),
                    center = secondaryAnchor,
                    radius = width * 0.78f * breath
                )
            )

            // Primary golden celestial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(noorColors.haloGlow, Color.Transparent),
                    center = primaryAnchor,
                    radius = width * 0.88f * breath
                )
            )

            // Quiet celestial star dust in nocturnal / dawn moods
            if (noorColors.isSacredNight) {
                val starPoints = listOf(
                    0.12f to 0.08f,
                    0.28f to 0.15f,
                    0.46f to 0.06f,
                    0.67f to 0.11f,
                    0.88f to 0.18f,
                    0.19f to 0.27f,
                    0.74f to 0.29f,
                    0.91f to 0.36f
                )
                starPoints.forEachIndexed { idx, (rx, ry) ->
                    val starAlpha = if (idx % 2 == 0) 0.22f * breath.coerceAtMost(1f) else 0.14f
                    drawCircle(
                        color = noorColors.goldSoft.copy(alpha = starAlpha),
                        radius = if (idx % 3 == 0) 1.7f else 1.1f,
                        center = Offset(width * rx, height * ry)
                    )
                }
            }
        }

        content()
    }
}
