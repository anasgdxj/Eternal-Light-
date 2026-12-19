package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Authentic Liquid Glass 2.0 material engine for ANASQOR.
 * Combines:
 * 1. Dynamic backdrop blur layer (real RenderEffect via Modifier.blur on Android 12+ for the
 *    translucent frost backing only, keeping child typography & icons razor-sharp).
 * 2. Pointer-tracked radial specular bloom & diagonal sheen sweep animations on hover/press.
 * 3. Prismatic directional rim highlights reacting to cursor position and theme mood.
 */
@Composable
fun anasqorLiquidGlassBrush(
    isDark: Boolean,
    baseSurface: Color,
    hoverProgress: Float = 0f,
    accentGlow: Color = Color.Transparent
): Brush {
    val topAlpha = (if (isDark) 0.80f else 0.88f) - (hoverProgress * 0.06f)
    val midAlpha = (if (isDark) 0.72f else 0.82f)
    val bottomAlpha = (if (isDark) 0.62f else 0.74f) - (hoverProgress * 0.04f)
    val specularAlpha = (if (isDark) 0.16f else 0.62f) + (hoverProgress * if (isDark) 0.14f else 0.18f)
    val specular = if (accentGlow != Color.Transparent) {
        Color.White.copy(alpha = specularAlpha * 0.78f)
    } else {
        Color.White.copy(alpha = specularAlpha)
    }

    return Brush.verticalGradient(
        colors = listOf(
            specular,
            baseSurface.copy(alpha = topAlpha.coerceIn(0.45f, 0.96f)),
            baseSurface.copy(alpha = midAlpha.coerceIn(0.45f, 0.94f)),
            baseSurface.copy(alpha = bottomAlpha.coerceIn(0.40f, 0.90f))
        )
    )
}

/**
 * Applies real optical blur strictly to background/atmospheric elements (API 31+)
 * while degrading gracefully on older Android releases.
 */
fun Modifier.anasqorBackdropBlur(
    radius: Dp,
    enabled: Boolean = true
): Modifier {
    if (!enabled || radius <= 0.dp) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius = radius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        this
    }
}

/**
 * Dynamic Liquid Glass modifier supporting hover/press pointer tracking, animated
 * backdrop sheen, cursor-tracked radial specular hotspots, and diagonal light sweeps.
 */
@Composable
fun Modifier.liquidGlassSurface(
    isDark: Boolean,
    baseSurface: Color,
    shape: Shape = RoundedCornerShape(16.dp),
    borderWidth: Dp = 0.75.dp,
    elevation: Dp = 6.dp,
    interactionSource: MutableInteractionSource? = null,
    accentColor: Color = LocalNoorColors.current.goldPrimary,
    highlighted: Boolean = false,
    enableHoverLift: Boolean = false
): Modifier {
    val resolvedInteraction = interactionSource ?: remember { MutableInteractionSource() }
    val isHovered by resolvedInteraction.collectIsHoveredAsState()
    val isPressed by resolvedInteraction.collectIsPressedAsState()

    var pointerActive by remember { mutableFloatStateOf(0f) }
    var targetPointerX by remember { mutableFloatStateOf(0.32f) }
    var targetPointerY by remember { mutableFloatStateOf(0.18f) }

    val activeTarget = if (isHovered || isPressed || pointerActive > 0.5f) 1f else 0f
    val hoverProgress by animateFloatAsState(
        targetValue = activeTarget,
        animationSpec = AnasqorPhysics.SnappySpring,
        label = "glass_hover_progress"
    )
    val smoothPointerX by animateFloatAsState(
        targetValue = targetPointerX,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "glass_pointer_x"
    )
    val smoothPointerY by animateFloatAsState(
        targetValue = targetPointerY,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "glass_pointer_y"
    )

    // Diagonal specular glint sweep triggered smoothly on hover or press
    val sweepAnim = remember { Animatable(0f) }
    LaunchedEffect(isHovered, isPressed) {
        if (isHovered || isPressed) {
            sweepAnim.snapTo(0f)
            sweepAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
            )
        } else {
            sweepAnim.snapTo(0f)
        }
    }

    val animatedElevation by animateDpAsState(
        targetValue = if (isHovered && enableHoverLift) elevation + 4.dp else elevation,
        animationSpec = tween(durationMillis = 220),
        label = "glass_elevation"
    )

    val hoverLiftScale by animateFloatAsState(
        targetValue = when {
            isPressed && enableHoverLift -> 0.985f
            isHovered && enableHoverLift -> 1.008f
            else -> 1f
        },
        animationSpec = AnasqorPhysics.TactilePressSpring,
        label = "glass_lift_scale"
    )

    val baseBorderColor by animateColorAsState(
        targetValue = when {
            highlighted -> accentColor.copy(alpha = 0.55f + 0.25f * hoverProgress)
            isDark -> Color.White.copy(alpha = 0.14f + 0.16f * hoverProgress)
            else -> Color.Black.copy(alpha = 0.08f + 0.08f * hoverProgress)
        },
        animationSpec = tween(durationMillis = 200),
        label = "glass_border_color"
    )

    val brush = anasqorLiquidGlassBrush(
        isDark = isDark,
        baseSurface = baseSurface,
        hoverProgress = hoverProgress,
        accentGlow = if (highlighted) accentColor else Color.Transparent
    )

    return this
        .graphicsLayer {
            if (enableHoverLift) {
                scaleX = hoverLiftScale
                scaleY = hoverLiftScale
            }
        }
        .shadow(
            elevation = animatedElevation,
            shape = shape,
            spotColor = if (highlighted) accentColor.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.34f),
            ambientColor = Color.Black.copy(alpha = 0.16f)
        )
        .clip(shape)
        .pointerInput(resolvedInteraction) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull()
                    when (event.type) {
                        PointerEventType.Enter, PointerEventType.Move -> {
                            pointerActive = 1f
                            if (change != null && size.width > 0 && size.height > 0) {
                                targetPointerX = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                targetPointerY = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                        PointerEventType.Press -> {
                            if (change != null && size.width > 0 && size.height > 0) {
                                targetPointerX = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                targetPointerY = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                        PointerEventType.Exit -> {
                            pointerActive = 0f
                        }
                    }
                }
            }
        }
        .background(brush, shape)
        .drawWithContent {
            // Subtle optical refraction caustics inside the glass surface behind content
            val w = size.width
            val h = size.height
            if (w > 0f && h > 0f) {
                val spotCenter = Offset(w * smoothPointerX, h * smoothPointerY)
                val spotRadius = maxOf(w, h) * (0.62f + 0.14f * hoverProgress)
                val restingAlpha = if (isDark) 0.055f else 0.12f
                val activeAlpha = if (isDark) 0.16f else 0.24f
                val hotspotAlpha = restingAlpha + (activeAlpha - restingAlpha) * hoverProgress

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = hotspotAlpha),
                            accentColor.copy(alpha = hotspotAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = spotCenter,
                        radius = spotRadius.coerceAtLeast(1f)
                    )
                )

                // Diagonal specular sweep animation on hover / press
                val sweep = sweepAnim.value
                if (sweep in 0.01f..0.99f) {
                    val sweepShift = -w * 0.45f + (w * 1.9f * sweep)
                    val bandAlpha = kotlin.math.sin(sweep * kotlin.math.PI).toFloat() *
                        (if (isDark) 0.20f else 0.34f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = bandAlpha * 0.45f),
                                Color.White.copy(alpha = bandAlpha),
                                Color.White.copy(alpha = bandAlpha * 0.45f),
                                Color.Transparent
                            ),
                            start = Offset(sweepShift - w * 0.28f, 0f),
                            end = Offset(sweepShift + w * 0.28f, h)
                        )
                    )
                }
            }

            // Sharp child content rendered crisply above glass backdrop & specular field
            drawContent()

            // Prismatic directional top-edge & pointer-following specular rim
            if (w > 0f && h > 0f) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val rimStart = Offset(
                    x = w * (smoothPointerX - 0.38f),
                    y = h * (smoothPointerY - 0.38f)
                )
                val rimEnd = Offset(
                    x = w * (smoothPointerX + 0.55f),
                    y = h * (smoothPointerY + 0.55f)
                )
                val specularRimColor = Color.White.copy(
                    alpha = (if (isDark) 0.28f else 0.72f) + hoverProgress * (if (isDark) 0.28f else 0.22f)
                )
                val accentRimColor = accentColor.copy(
                    alpha = (if (highlighted) 0.48f else 0.16f) + hoverProgress * 0.26f
                )
                drawOutline(
                    outline = outline,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            specularRimColor,
                            accentRimColor,
                            Color.Transparent,
                            specularRimColor.copy(alpha = specularRimColor.alpha * 0.35f)
                        ),
                        start = rimStart,
                        end = rimEnd
                    ),
                    style = Stroke(width = (borderWidth + (0.4.dp * hoverProgress)).toPx())
                )
            }
        }
        .border(borderWidth, baseBorderColor, shape)
}

/**
 * Full-compositor frosted backdrop container that applies a real RenderEffect blur
 * to a dedicated background frost layer while keeping children 100% sharp.
 */
@Composable
fun LiquidGlassBackdropBox(
    modifier: Modifier = Modifier,
    isDark: Boolean = LocalNoorColors.current.isSacredNight,
    baseSurface: Color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
    accentColor: Color = LocalNoorColors.current.goldPrimary,
    shape: Shape = RoundedCornerShape(16.dp),
    borderWidth: Dp = 0.75.dp,
    elevation: Dp = 6.dp,
    highlighted: Boolean = false,
    enableHoverLift: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    restBlurRadius: Dp = 14.dp,
    hoverBlurRadius: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val resolvedInteraction = interactionSource ?: remember { MutableInteractionSource() }
    val isHovered by resolvedInteraction.collectIsHoveredAsState()
    val isPressed by resolvedInteraction.collectIsPressedAsState()

    val blurRadius by animateDpAsState(
        targetValue = if (isHovered || isPressed) hoverBlurRadius else restBlurRadius,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "glass_backdrop_blur"
    )

    Box(
        modifier = modifier.liquidGlassSurface(
            isDark = isDark,
            baseSurface = baseSurface,
            shape = shape,
            borderWidth = borderWidth,
            elevation = elevation,
            interactionSource = resolvedInteraction,
            accentColor = accentColor,
            highlighted = highlighted,
            enableHoverLift = enableHoverLift
        )
    ) {
        // Dedicated blurred refraction veil behind sharp foreground content
        Box(
            modifier = Modifier
                .matchParentSize()
                .anasqorBackdropBlur(radius = blurRadius)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isHovered || isPressed) 0.14f else 0.06f),
                            baseSurface.copy(alpha = if (isDark) 0.18f else 0.22f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}
