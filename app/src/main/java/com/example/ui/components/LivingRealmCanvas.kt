package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalNoorColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun LivingRealmCanvas(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    content: @Composable () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val backgroundBrush = if (noorColors.isSacredNight) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF090B0F), Color(0xFF101116), Color(0xFF090B0F))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFF8F6F0), Color(0xFFF0EEE8), Color(0xFFF8F6F0))
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(hazeState?.let { Modifier.hazeSource(it, zIndex = 0f) } ?: Modifier)
                .background(backgroundBrush)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowStrength = if (noorColors.isSacredNight) 0.15f else 0.075f
                val glowRadius = size.maxDimension * 0.52f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            noorColors.goldPrimary.copy(alpha = glowStrength),
                            noorColors.goldPrimary.copy(alpha = glowStrength * 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.94f, size.height * 0.12f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(size.width * 0.94f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            noorColors.emeraldAccent.copy(alpha = glowStrength * 0.48f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.02f, size.height * 0.72f),
                        radius = glowRadius * 0.82f
                    ),
                    radius = glowRadius * 0.82f,
                    center = Offset(size.width * 0.02f, size.height * 0.72f)
                )
            }
        }
        content()
    }
}
