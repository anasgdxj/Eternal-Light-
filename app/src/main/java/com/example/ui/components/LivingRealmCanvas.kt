package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNoorColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Immutable
private data class TouchLightRipple(
    val id: Long,
    val origin: Offset,
    val createdTimeNanos: Long
)

/**
 * Continuously breathing, kinetic world canvas integrating the physics-driven
 * SacredLightParticleCanvas, flowing ambient aurora waves, rotating sacred geometry,
 * 3D parallax pointer tracking, and non-blocking expanding touch light ripples.
 */
@Composable
fun LivingRealmCanvas(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val bgTop = noorColors.skyTop
    val bgMid = MaterialTheme.colorScheme.surfaceContainer
    val bgHorizon = noorColors.skyHorizon
    val gold = noorColors.goldPrimary
    val goldSoft = noorColors.goldSoft
    val emerald = noorColors.emeraldAccent
    val halo = noorColors.haloGlow

    var pointerNormalized by remember { mutableStateOf(Offset(0.5f, 0.25f)) }
    var isPointerActive by remember { mutableStateOf(false) }
    var lastTouchNormalized by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var touchBurstTrigger by remember { mutableLongStateOf(0L) }
    val ripples = remember { mutableStateListOf<TouchLightRipple>() }
    var rippleSeq by remember { mutableLongStateOf(0L) }

    val smoothPointerX by animateFloatAsState(
        targetValue = pointerNormalized.x,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 90f),
        label = "parallax_x"
    )
    val smoothPointerY by animateFloatAsState(
        targetValue = pointerNormalized.y,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 90f),
        label = "parallax_y"
    )

    val infinite = rememberInfiniteTransition(label = "living_realm_motion")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val breathScale by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val latticeRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 72000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lattice_rot"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgMid, bgHorizon)
                )
            )
            // Non-blocking Initial pass pointer observation for particle swirl, sparks & parallax
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val anyPressed = event.changes.any { it.pressed }
                        isPointerActive = anyPressed
                        val change = event.changes.firstOrNull() ?: continue
                        val w = size.width.coerceAtLeast(1)
                        val h = size.height.coerceAtLeast(1)
                        val norm = Offset(
                            x = (change.position.x / w).coerceIn(0f, 1f),
                            y = (change.position.y / h).coerceIn(0f, 1f)
                        )
                        pointerNormalized = norm

                        if (change.pressed && !change.previousPressed) {
                            val nowNanos = System.nanoTime()
                            lastTouchNormalized = norm
                            touchBurstTrigger = nowNanos
                            ripples.removeAll { (nowNanos - it.createdTimeNanos) > 1_100_000_000L }
                            if (ripples.size >= 5) ripples.removeAt(0)
                            ripples.add(
                                TouchLightRipple(
                                    id = ++rippleSeq,
                                    origin = change.position,
                                    createdTimeNanos = nowNanos
                                )
                            )
                        }
                    }
                }
            }
    ) {
        // Layer 1: Atmospheric Halos, Flowing Aurora Waves & Sacred Lattice
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = min(w, h)

            // Reactive Parallax Celestial Light Core
            val focalCenter = Offset(
                x = w * (0.35f + smoothPointerX * 0.30f),
                y = h * (0.10f + smoothPointerY * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        halo,
                        emerald.copy(alpha = if (noorColors.isSacredNight) 0.10f else 0.08f),
                        Color.Transparent
                    ),
                    center = focalCenter,
                    radius = maxDim * 0.85f * breathScale
                ),
                radius = maxDim * 0.85f * breathScale,
                center = focalCenter
            )

            // Continuously Shifting Ambient Aurora Light Waves
            val wavePathTop = Path().apply {
                val baseY = h * 0.22f + (smoothPointerY - 0.5f) * 28f
                moveTo(0f, baseY)
                val step = (w / 10f).coerceAtLeast(24f)
                var x = 0f
                while (x <= w + step) {
                    val yOffset = sin(wavePhase + (x / w) * 4.2f) * 26.dp.toPx()
                    lineTo(x, baseY + yOffset)
                    x += step
                }
            }
            drawPath(
                path = wavePathTop,
                color = gold.copy(alpha = if (noorColors.isSacredNight) 0.10f else 0.12f),
                style = Stroke(width = 1.5.dp.toPx())
            )

            val wavePathLow = Path().apply {
                val baseY = h * 0.78f - (smoothPointerY - 0.5f) * 20f
                moveTo(0f, baseY)
                val step = (w / 10f).coerceAtLeast(24f)
                var x = 0f
                while (x <= w + step) {
                    val yOffset = cos(wavePhase * 0.85f + (x / w) * 3.5f) * 22.dp.toPx()
                    lineTo(x, baseY + yOffset)
                    x += step
                }
            }
            drawPath(
                path = wavePathLow,
                color = emerald.copy(alpha = if (noorColors.isSacredNight) 0.09f else 0.11f),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Breathing Sacred Eight-Pointed Lattice with 3D parallax
            val latticeCenter = Offset(
                x = w * 0.16f + (smoothPointerX - 0.5f) * 24f,
                y = h * 0.16f + (smoothPointerY - 0.5f) * 24f
            )
            val latticeRadius = maxDim * 0.23f * (0.95f + (breathScale - 1f) * 0.35f)
            val latticeStroke = gold.copy(alpha = if (noorColors.isSacredNight) 0.07f else 0.09f)
            rotate(degrees = latticeRotation, pivot = latticeCenter) {
                drawRect(
                    color = latticeStroke,
                    topLeft = Offset(latticeCenter.x - latticeRadius, latticeCenter.y - latticeRadius),
                    size = Size(latticeRadius * 2f, latticeRadius * 2f),
                    style = Stroke(width = 1.3.dp.toPx())
                )
            }
            rotate(degrees = latticeRotation + 45f, pivot = latticeCenter) {
                drawRect(
                    color = latticeStroke,
                    topLeft = Offset(latticeCenter.x - latticeRadius, latticeCenter.y - latticeRadius),
                    size = Size(latticeRadius * 2f, latticeRadius * 2f),
                    style = Stroke(width = 1.3.dp.toPx())
                )
            }

            // Touch Light Refraction Ripples
            val nowNanos = System.nanoTime()
            ripples.forEach { ripple ->
                val elapsedSec = ((nowNanos - ripple.createdTimeNanos) / 1_000_000_000f).coerceIn(0f, 1.1f)
                val progress = (elapsedSec / 1.0f).coerceIn(0f, 1f)
                if (progress < 1f) {
                    val alpha = (1f - progress) * 0.36f
                    val radius = (18f + progress * 145f).dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(goldSoft.copy(alpha = alpha * 0.45f), Color.Transparent),
                            center = ripple.origin,
                            radius = radius
                        ),
                        radius = radius,
                        center = ripple.origin
                    )
                    drawCircle(
                        color = gold.copy(alpha = alpha),
                        radius = radius,
                        center = ripple.origin,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }

        // Layer 2: Multi-Depth Physics Particle System
        SacredLightParticleCanvas(
            pointerNormalized = Offset(smoothPointerX, smoothPointerY),
            isPointerActive = isPointerActive,
            touchBurstTrigger = touchBurstTrigger,
            lastTouchNormalized = lastTouchNormalized
        )

        // Layer 3: Foreground Realm Content
        content()
    }
}
