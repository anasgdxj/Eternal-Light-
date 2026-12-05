package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNoorColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Multi-layered spiritual light particle entity in normalized screen coordinates (0f..1f).
 */
data class SacredLightParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val baseRadiusDp: Float,
    val depthLayer: Int, // 0 = far dust, 1 = mid motes, 2 = near radiant bokeh
    val baseAlpha: Float,
    val twinkleSpeed: Float,
    val twinklePhase: Float,
    val hueVariant: Int // 0 = Gold Primary, 1 = Gold Soft, 2 = Emerald Accent
)

data class TouchSparkParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radiusDp: Float,
    var life: Float, // 1f -> 0f
    val maxLifeSeconds: Float,
    val isEmerald: Boolean
)

/**
 * Pure Kotlin physics engine driving calm organic drift, curl-like flow fields,
 * subtle pointer attraction, and decaying touch light sparks.
 */
object SacredParticlePhysics {

    fun createInitialField(count: Int = 54, seed: Int = 1447): MutableList<SacredLightParticle> {
        val rng = Random(seed)
        return MutableList(count) { idx ->
            val depth = when {
                idx % 7 == 0 -> 2
                idx % 3 == 0 -> 1
                else -> 0
            }
            val radius = when (depth) {
                2 -> 4.2f + rng.nextFloat() * 3.8f
                1 -> 2.1f + rng.nextFloat() * 1.9f
                else -> 1.1f + rng.nextFloat() * 1.1f
            }
            val upwardSpeed = when (depth) {
                2 -> -(0.012f + rng.nextFloat() * 0.010f)
                1 -> -(0.008f + rng.nextFloat() * 0.008f)
                else -> -(0.004f + rng.nextFloat() * 0.005f)
            }
            SacredLightParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                vx = (rng.nextFloat() - 0.5f) * 0.008f,
                vy = upwardSpeed,
                baseRadiusDp = radius,
                depthLayer = depth,
                baseAlpha = when (depth) {
                    2 -> 0.28f + rng.nextFloat() * 0.22f
                    1 -> 0.38f + rng.nextFloat() * 0.30f
                    else -> 0.25f + rng.nextFloat() * 0.25f
                },
                twinkleSpeed = 0.8f + rng.nextFloat() * 1.8f,
                twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
                hueVariant = idx % 3
            )
        }
    }

    fun spawnTouchSparks(
        targetList: MutableList<TouchSparkParticle>,
        normalizedOrigin: Offset,
        count: Int = 10,
        seed: Long = System.nanoTime()
    ) {
        val rng = Random(seed)
        for (i in 0 until count) {
            if (targetList.size >= 48) {
                targetList.removeAt(0)
            }
            val angle = (2.0 * PI * i / count) + (rng.nextDouble() - 0.5) * 0.45
            val speed = 0.045f + rng.nextFloat() * 0.075f
            targetList.add(
                TouchSparkParticle(
                    x = normalizedOrigin.x,
                    y = normalizedOrigin.y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat() - 0.015f,
                    radiusDp = 1.6f + rng.nextFloat() * 2.0f,
                    life = 1f,
                    maxLifeSeconds = 0.9f + rng.nextFloat() * 0.6f,
                    isEmerald = i % 3 == 0
                )
            )
        }
    }

    fun stepField(
        particles: List<SacredLightParticle>,
        sparks: MutableList<TouchSparkParticle>,
        dtSeconds: Float,
        elapsedSeconds: Float,
        pointerNormalized: Offset?,
        isPointerActive: Boolean
    ) {
        val dt = dtSeconds.coerceIn(0.001f, 0.05f)

        for (p in particles) {
            // Smooth harmonic flow-field perturbation (organic calm floating)
            val angle = sin(p.y * 5.2f + elapsedSeconds * 0.28f + p.twinklePhase) * 1.15f +
                cos(p.x * 4.4f - elapsedSeconds * 0.22f) * 0.85f
            val flowAx = cos(angle) * 0.0065f * (1f + p.depthLayer * 0.25f)
            val flowAy = sin(angle) * 0.0035f - 0.0028f * (1f + p.depthLayer * 0.2f)

            p.vx = (p.vx + flowAx * dt) * 0.988f
            p.vy = (p.vy + flowAy * dt) * 0.988f

            // Gentle pointer magnetic swirl when touching or dragging
            if (isPointerActive && pointerNormalized != null) {
                val dx = pointerNormalized.x - p.x
                val dy = pointerNormalized.y - p.y
                val dist = hypot(dx, dy)
                if (dist in 0.015f..0.32f) {
                    val pull = (1f - dist / 0.32f) * 0.055f * (1f + p.depthLayer * 0.2f)
                    // Swirl tangent + slight gentle pull
                    p.vx += ((dx / dist) * pull - (dy / dist) * pull * 0.45f) * dt
                    p.vy += ((dy / dist) * pull + (dx / dist) * pull * 0.45f) * dt
                }
            }

            // Clamp velocity so motion always stays serene and meditative
            val maxSpeed = 0.045f + p.depthLayer * 0.015f
            p.vx = p.vx.coerceIn(-maxSpeed, maxSpeed)
            p.vy = p.vy.coerceIn(-maxSpeed, maxSpeed * 0.4f)

            p.x += p.vx * dt
            p.y += p.vy * dt

            // Seamless wrap around normalized viewport
            if (p.x < -0.04f) p.x += 1.08f else if (p.x > 1.04f) p.x -= 1.08f
            if (p.y < -0.05f) p.y += 1.10f else if (p.y > 1.05f) p.y -= 1.10f
        }

        // Update decaying touch light sparks
        val iter = sparks.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.vx *= 0.95f
            s.vy = (s.vy - 0.025f * dt) * 0.95f
            s.life -= dt / s.maxLifeSeconds
            if (s.life <= 0f) {
                iter.remove()
            }
        }
    }
}

/**
 * Full-bleed Jetpack Compose Canvas particle field rendering 3 depth layers of serene drifting light,
 * subtle harmonic constellation filaments, starlight cross-glints, and reactive touch sparks.
 */
@Composable
fun SacredLightParticleCanvas(
    pointerNormalized: Offset,
    isPointerActive: Boolean,
    touchBurstTrigger: Long,
    lastTouchNormalized: Offset,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val goldPrimary = noorColors.goldPrimary
    val goldSoft = noorColors.goldSoft
    val emeraldAccent = noorColors.emeraldAccent
    val isNight = noorColors.isSacredNight

    val particles = remember { SacredParticlePhysics.createInitialField(count = 54) }
    val touchSparks = remember { mutableListOf<TouchSparkParticle>() }
    var elapsedSecondsState by remember { mutableLongStateOf(0L) }
    var elapsedSecFloat by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(touchBurstTrigger) {
        if (touchBurstTrigger > 0L) {
            SacredParticlePhysics.spawnTouchSparks(
                targetList = touchSparks,
                normalizedOrigin = lastTouchNormalized,
                count = 11,
                seed = touchBurstTrigger
            )
        }
    }

    LaunchedEffect(Unit) {
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNanos = frameNanos
                elapsedSecFloat += dt
                SacredParticlePhysics.stepField(
                    particles = particles,
                    sparks = touchSparks,
                    dtSeconds = dt,
                    elapsedSeconds = elapsedSecFloat,
                    pointerNormalized = pointerNormalized,
                    isPointerActive = isPointerActive
                )
                elapsedSecondsState = frameNanos
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Trigger frame invalidation cleanly on every animation tick
        @Suppress("UNUSED_EXPRESSION")
        elapsedSecondsState

        val w = size.width
        val h = size.height
        val intensityScale = if (isNight) 1.0f else 0.78f
        val parallaxBiasX = (pointerNormalized.x - 0.5f)
        val parallaxBiasY = (pointerNormalized.y - 0.5f)

        // 1. Subtle Sacred Harmonic Filaments between nearby mid-layer particles
        val midParticles = particles.filter { it.depthLayer == 1 }
        for (i in midParticles.indices) {
            val a = midParticles[i]
            for (j in (i + 1) until midParticles.size) {
                val b = midParticles[j]
                val dist = hypot(a.x - b.x, a.y - b.y)
                if (dist < 0.135f) {
                    val linkAlpha = (1f - dist / 0.135f) * 0.13f * intensityScale
                    val ax = (a.x * w) + parallaxBiasX * 16.dp.toPx()
                    val ay = (a.y * h) + parallaxBiasY * 16.dp.toPx()
                    val bx = (b.x * w) + parallaxBiasX * 16.dp.toPx()
                    val by = (b.y * h) + parallaxBiasY * 16.dp.toPx()
                    drawLine(
                        color = goldPrimary.copy(alpha = linkAlpha),
                        start = Offset(ax, ay),
                        end = Offset(bx, by),
                        strokeWidth = 0.85.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 2. Render 3 Depth Layers of Luminous Floating Particles
        for (p in particles) {
            val parallaxStrength = when (p.depthLayer) {
                2 -> 30.dp.toPx()
                1 -> 16.dp.toPx()
                else -> 7.dp.toPx()
            }
            val cx = p.x * w + parallaxBiasX * parallaxStrength
            val cy = p.y * h + parallaxBiasY * parallaxStrength

            val twinkle = 0.52f + 0.48f * sin(elapsedSecFloat * p.twinkleSpeed + p.twinklePhase)
            val alpha = (p.baseAlpha * twinkle * intensityScale).coerceIn(0.04f, 0.92f)
            val baseColor = when (p.hueVariant) {
                2 -> emeraldAccent
                1 -> goldSoft
                else -> goldPrimary
            }
            val coreRadius = p.baseRadiusDp.dp.toPx()
            val haloRadius = coreRadius * if (p.depthLayer == 2) 4.4f else 3.1f

            // Soft glowing radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        baseColor.copy(alpha = alpha * if (p.depthLayer == 2) 0.48f else 0.65f),
                        baseColor.copy(alpha = alpha * 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = Offset(cx, cy)
            )

            // Crisp luminous core
            drawCircle(
                color = baseColor.copy(alpha = (alpha * 1.1f).coerceAtMost(0.95f)),
                radius = coreRadius * (0.45f + 0.15f * twinkle),
                center = Offset(cx, cy)
            )

            // Celestial 4-point starlight cross-glint on bright foreground motes
            if (p.depthLayer == 1 && twinkle > 0.78f) {
                val glintLen = coreRadius * 2.4f * twinkle
                val glintColor = goldSoft.copy(alpha = alpha * 0.65f)
                drawLine(
                    color = glintColor,
                    start = Offset(cx - glintLen, cy),
                    end = Offset(cx + glintLen, cy),
                    strokeWidth = 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = glintColor,
                    start = Offset(cx, cy - glintLen),
                    end = Offset(cx, cy + glintLen),
                    strokeWidth = 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // 3. Render Transient Reactive Touch Sparks
        for (spark in touchSparks) {
            val sx = spark.x * w
            val sy = spark.y * h
            val sparkAlpha = (spark.life * spark.life * 0.82f * intensityScale).coerceIn(0f, 1f)
            val sparkColor = if (spark.isEmerald) emeraldAccent else goldSoft
            val r = spark.radiusDp.dp.toPx() * (0.6f + 0.5f * spark.life)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(sparkColor.copy(alpha = sparkAlpha), Color.Transparent),
                    center = Offset(sx, sy),
                    radius = r * 3.2f
                ),
                radius = r * 3.2f,
                center = Offset(sx, sy)
            )
            drawCircle(
                color = sparkColor.copy(alpha = sparkAlpha),
                radius = r * 0.65f,
                center = Offset(sx, sy)
            )
        }
    }
}
