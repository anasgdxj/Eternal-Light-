package com.example.blurshield.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.Shader
import android.hardware.input.InputManager
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.blurshield.model.DetectionResult
import com.example.blurshield.model.NormalizedBlurRect
import com.example.blurshield.model.ProtectionMode
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorAlAbadTheme
import com.example.ui.theme.NoorLightingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val DEFAULT_PEEK_TIMEOUT_MS = 4000L
private const val HOLD_TO_PEEK_PRESS_DELAY_MS = 160L
private const val DEFAULT_MAX_OBSCURING_OPACITY = 0.8f

private data class OverlayRenderState(
    val detection: DetectionResult = DetectionResult(),
    val mode: ProtectionMode = ProtectionMode.SMART,
    val blurIntensity: Float = 0.85f,
    val holdToPeekEnabled: Boolean = true,
    val isPeeking: Boolean = false,
    val peekProgressFraction: Float = 0f,
    val isPaused: Boolean = false,
    val lightingMode: NoorLightingMode = NoorLightingMode.SACRED_NIGHT
) {
    val hasActiveMask: Boolean
        get() = !isPaused && !isPeeking && detection.hasProtectedContent
}

/**
 * Dual-window [WindowManager] (`TYPE_APPLICATION_OVERLAY`) controller:
 * 1. Hardware-accelerated pass-through mask layer (`FLAG_NOT_TOUCHABLE` + `FLAG_HARDWARE_ACCELERATED`)
 *    drawing spring-smoothed frosted blur (`RenderEffect` on API 31+) and mosaic pixelation over
 *    flagged regions while respecting Android 12+ `maximumObscuringOpacityForTouch` so underlying
 *    apps stay interactive.
 * 2. Draggable floating "Hold to Peek" (`اضغط مطولاً للمعاينة`) pill with deliberate hold threshold,
 *    haptic confirmation, countdown progress bar, and guaranteed automatic re-blur.
 */
class OverlayBlurController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
    private val onPeekStateChanged: (Boolean) -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private val maxSafeTouchOpacity: Float = resolveMaxObscuringOpacity(context)
    private val renderState = MutableStateFlow(OverlayRenderState())

    private var maskOverlayView: ComposeView? = null
    private var maskParams: WindowManager.LayoutParams? = null
    private var peekHandleView: ComposeView? = null
    private var peekHandleParams: WindowManager.LayoutParams? = null
    private var autoReblurJob: Job? = null

    fun attach(): Boolean {
        if (!Settings.canDrawOverlays(context)) return false
        val wm = windowManager ?: return false

        if (maskOverlayView == null) {
            val params = createMaskLayoutParams()
            maskParams = params
            val view = ComposeView(context).apply {
                setViewTreeLifecycleOwner(lifecycleOwner)
                setViewTreeViewModelStoreOwner(viewModelStoreOwner)
                setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
                setContent {
                    val state by renderState.collectAsStateWithLifecycle()
                    NoorAlAbadTheme(lightingMode = state.lightingMode) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            BlurMaskCanvasLayer(state = state)
                        }
                    }
                }
            }
            maskOverlayView = view
            runCatching { wm.addView(view, params) }.onFailure {
                maskOverlayView = null
                maskParams = null
                return false
            }
        }

        if (peekHandleView == null) {
            val handleParams = createPeekHandleLayoutParams()
            peekHandleParams = handleParams
            val handleView = ComposeView(context).apply {
                setViewTreeLifecycleOwner(lifecycleOwner)
                setViewTreeViewModelStoreOwner(viewModelStoreOwner)
                setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
                setContent {
                    val state by renderState.collectAsStateWithLifecycle()
                    NoorAlAbadTheme(lightingMode = state.lightingMode) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            val showHandle = !state.isPaused &&
                                state.holdToPeekEnabled &&
                                (state.detection.hasProtectedContent || state.isPeeking)
                            AnimatedVisibility(
                                visible = showHandle,
                                enter = fadeIn(tween(180)),
                                exit = fadeOut(tween(180))
                            ) {
                                HoldToPeekHandlePill(
                                    isPeeking = state.isPeeking,
                                    peekProgressFraction = state.peekProgressFraction,
                                    onStartPeek = { startTemporaryPeek() },
                                    onEndPeek = { endTemporaryPeek() },
                                    onDragBy = { dx, dy -> repositionPeekHandle(dx, dy) }
                                )
                            }
                        }
                    }
                }
            }
            peekHandleView = handleView
            runCatching { wm.addView(handleView, handleParams) }.onFailure {
                peekHandleView = null
                peekHandleParams = null
            }
        }
        return true
    }

    fun updateDetection(
        result: DetectionResult,
        mode: ProtectionMode,
        blurIntensity: Float,
        holdToPeekEnabled: Boolean,
        isPaused: Boolean,
        lightingMode: NoorLightingMode
    ) {
        renderState.update {
            it.copy(
                detection = result,
                mode = mode,
                blurIntensity = blurIntensity,
                holdToPeekEnabled = holdToPeekEnabled,
                isPaused = isPaused,
                lightingMode = lightingMode
            )
        }
        updateMaskWindowParams()
    }

    fun triggerTimedPeek(durationMs: Long = 3500L) {
        startTemporaryPeek(maxDurationMs = durationMs)
    }

    private fun startTemporaryPeek(maxDurationMs: Long = DEFAULT_PEEK_TIMEOUT_MS) {
        autoReblurJob?.cancel()
        renderState.update { it.copy(isPeeking = true, peekProgressFraction = 1f) }
        onPeekStateChanged(true)
        updateMaskWindowParams()

        autoReblurJob = scope.launch {
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < maxDurationMs) {
                delay(stepMs)
                elapsed += stepMs
                val remaining = (1f - elapsed.toFloat() / maxDurationMs.toFloat()).coerceIn(0f, 1f)
                renderState.update { it.copy(peekProgressFraction = remaining) }
            }
            endTemporaryPeek()
        }
    }

    private fun endTemporaryPeek() {
        autoReblurJob?.cancel()
        autoReblurJob = null
        if (renderState.value.isPeeking || renderState.value.peekProgressFraction > 0f) {
            renderState.update { it.copy(isPeeking = false, peekProgressFraction = 0f) }
            onPeekStateChanged(false)
            updateMaskWindowParams()
        }
    }

    private fun repositionPeekHandle(deltaX: Float, deltaY: Float) {
        val wm = windowManager ?: return
        val params = peekHandleParams ?: return
        val view = peekHandleView ?: return
        if (!view.isAttachedToWindow) return

        val metrics = context.resources.displayMetrics
        val marginPx = (10 * metrics.density).roundToInt()
        val maxX = (metrics.widthPixels - view.width - marginPx).coerceAtLeast(marginPx)
        val maxY = (metrics.heightPixels - view.height - marginPx).coerceAtLeast(marginPx)

        // Gravity is TOP | END, so dragging left increases x offset from the right edge.
        params.x = (params.x - deltaX.roundToInt()).coerceIn(marginPx, maxX)
        params.y = (params.y + deltaY.roundToInt()).coerceIn(marginPx, maxY)
        runCatching { wm.updateViewLayout(view, params) }
    }

    private fun updateMaskWindowParams() {
        val params = maskParams ?: return
        val view = maskOverlayView ?: return
        val wm = windowManager ?: return
        val state = renderState.value

        val shouldBlurBehind = state.hasActiveMask && state.detection.shouldMaskWholeScreen
        // Keep partial-region window opacity within Android 12+ touch pass-through limits
        // so users can keep scrolling underlying apps smoothly.
        val desiredWindowAlpha = if (shouldBlurBehind) 1.0f else maxSafeTouchOpacity
        var changed = false

        if (params.alpha != desiredWindowAlpha) {
            params.alpha = desiredWindowAlpha
            changed = true
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val prevFlags = params.flags
            val prevRadius = params.blurBehindRadius
            if (shouldBlurBehind) {
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                params.blurBehindRadius = (32 + (state.blurIntensity * 48f)).roundToInt()
            } else {
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                params.blurBehindRadius = 0
            }
            if (params.flags != prevFlags || params.blurBehindRadius != prevRadius) {
                changed = true
            }
        }

        if (changed && view.isAttachedToWindow) {
            runCatching { wm.updateViewLayout(view, params) }
        }
    }

    private fun createMaskLayoutParams(): WindowManager.LayoutParams {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            alpha = maxSafeTouchOpacity
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            gravity = Gravity.TOP or Gravity.START
        }
    }

    private fun createPeekHandleLayoutParams(): WindowManager.LayoutParams {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = (14 * context.resources.displayMetrics.density).roundToInt()
            y = (84 * context.resources.displayMetrics.density).roundToInt()
        }
    }

    private fun resolveMaxObscuringOpacity(ctx: Context): Float {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val inputManager = ctx.getSystemService(InputManager::class.java)
            val systemMax = runCatching { inputManager?.maximumObscuringOpacityForTouch }.getOrNull()
            if (systemMax != null && systemMax in 0.1f..1.0f) {
                return systemMax
            }
        }
        return DEFAULT_MAX_OBSCURING_OPACITY
    }

    fun detach() {
        autoReblurJob?.cancel()
        autoReblurJob = null
        val wm = windowManager ?: return
        maskOverlayView?.let { view ->
            if (view.isAttachedToWindow) {
                runCatching { wm.removeViewImmediate(view) }
            }
        }
        peekHandleView?.let { view ->
            if (view.isAttachedToWindow) {
                runCatching { wm.removeViewImmediate(view) }
            }
        }
        maskOverlayView = null
        peekHandleView = null
        maskParams = null
        peekHandleParams = null
    }
}

@Composable
private fun BlurMaskCanvasLayer(state: OverlayRenderState) {
    val noorColors = LocalNoorColors.current
    val maskAlpha by animateFloatAsState(
        targetValue = if (state.hasActiveMask) state.blurIntensity.coerceIn(0.45f, 1f) else 0f,
        animationSpec = tween(180),
        label = "blur_mask_alpha"
    )
    if (maskAlpha <= 0.01f) return

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .alpha(maskAlpha)
    ) {
        val fullWidthPx = constraints.maxWidth.toFloat()
        val fullHeightPx = constraints.maxHeight.toFloat()

        if (state.detection.shouldMaskWholeScreen) {
            val blurRadiusPx = (24f + (state.blurIntensity * 28f))
            val fullBlurModifier = rememberHardwareBlurModifier(radiusPx = blurRadiusPx)
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(fullBlurModifier)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = noorColors.glassSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, noorColors.goldPrimary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = noorColors.goldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "نور للأبد • تم حجب المشهد لحماية البصر",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.textPrimary
                        )
                    }
                }
            }
        } else {
            state.detection.regions.forEachIndexed { index, region ->
                PixelatedShieldPatch(
                    regionIndex = index,
                    region = region,
                    blurIntensity = state.blurIntensity,
                    fullWidthPx = fullWidthPx,
                    fullHeightPx = fullHeightPx
                )
            }
        }
    }
}

@Composable
private fun PixelatedShieldPatch(
    regionIndex: Int,
    region: NormalizedBlurRect,
    blurIntensity: Float,
    fullWidthPx: Float,
    fullHeightPx: Float
) {
    val noorColors = LocalNoorColors.current
    val baseColor = MaterialTheme.colorScheme.surface
    val accentPrimary = noorColors.emeraldAccent
    val accentGold = noorColors.goldPrimary
    val density = LocalDensity.current

    val targetLeftPx = (region.leftFraction * fullWidthPx).roundToInt()
    val targetTopPx = (region.topFraction * fullHeightPx).roundToInt()
    val targetWidthDp = with(density) {
        ((region.rightFraction - region.leftFraction) * fullWidthPx)
            .roundToInt()
            .coerceAtLeast(56)
            .toDp()
    }
    val targetHeightDp = with(density) {
        ((region.bottomFraction - region.topFraction) * fullHeightPx)
            .roundToInt()
            .coerceAtLeast(56)
            .toDp()
    }

    val animatedLeftPx by animateIntAsState(
        targetValue = targetLeftPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "patch_x_$regionIndex"
    )
    val animatedTopPx by animateIntAsState(
        targetValue = targetTopPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "patch_y_$regionIndex"
    )
    val animatedWidthDp by animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "patch_w_$regionIndex"
    )
    val animatedHeightDp by animateDpAsState(
        targetValue = targetHeightDp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "patch_h_$regionIndex"
    )

    val blurRadiusPx = (14f + (blurIntensity * 26f))
    val blurModifier = rememberHardwareBlurModifier(radiusPx = blurRadiusPx)

    val patchShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .offset { IntOffset(animatedLeftPx, animatedTopPx) }
            .size(animatedWidthDp, animatedHeightDp)
            .clip(patchShape)
            .border(width = 1.2.dp, color = accentGold.copy(alpha = 0.42f), shape = patchShape)
    ) {
        // Layered frosted pixelation grid blurred inside the clipped frame keeps the border crisp
        // and guarantees reliable concealment even when window-level FLAG_BLUR_BEHIND is throttled.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        ) {
            val corner = CornerRadius(20.dp.toPx(), 20.dp.toPx())
            drawRoundRect(
                color = baseColor.copy(alpha = 0.96f),
                cornerRadius = corner
            )
            val cellSize = (12f + (blurIntensity * 6f)).dp.toPx()
            val cols = (size.width / cellSize).toInt().coerceAtLeast(2)
            val rows = (size.height / cellSize).toInt().coerceAtLeast(2)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val shade = when ((r + c) % 3) {
                        0 -> accentPrimary.copy(alpha = 0.24f)
                        1 -> accentGold.copy(alpha = 0.16f)
                        else -> baseColor.copy(alpha = 0.42f)
                    }
                    drawRect(
                        color = shade,
                        topLeft = Offset(c * cellSize, r * cellSize),
                        size = Size(cellSize, cellSize)
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberHardwareBlurModifier(radiusPx: Float): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return Modifier
    val effect = remember(radiusPx.roundToInt()) {
        RenderEffect.createBlurEffect(
            radiusPx,
            radiusPx,
            Shader.TileMode.CLAMP
        ).asComposeRenderEffect()
    }
    return Modifier.graphicsLayer {
        renderEffect = effect
    }
}

@Composable
private fun HoldToPeekHandlePill(
    isPeeking: Boolean,
    peekProgressFraction: Float,
    onStartPeek: () -> Unit,
    onEndPeek: () -> Unit,
    onDragBy: (Float, Float) -> Unit
) {
    val noorColors = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    val containerColor = if (isPeeking) noorColors.goldPrimary else noorColors.glassSurface.copy(alpha = 0.94f)
    val contentColor = if (isPeeking) MaterialTheme.colorScheme.onPrimary else noorColors.textPrimary
    val iconColor = if (isPeeking) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary
    val borderColor = if (isPeeking) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f) else noorColors.goldPrimary.copy(alpha = 0.6f)

    // Brief visual pulse when entering/exiting peek state
    val scale by animateFloatAsState(
        targetValue = if (isPeeking) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "peek_pill_scale"
    )

    LaunchedEffect(isPeeking) {
        if (isPeeking) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startTimeNs = System.nanoTime()
                    var dragging = false
                    var peekStarted = false
                    var totalDx = 0f
                    var totalDy = 0f

                    try {
                        while (!dragging && !peekStarted) {
                            val elapsedMs = (System.nanoTime() - startTimeNs) / 1_000_000L
                            val remainingMs = HOLD_TO_PEEK_PRESS_DELAY_MS - elapsedMs
                            if (remainingMs <= 0L) {
                                peekStarted = true
                                onStartPeek()
                                break
                            }

                            val event = withTimeoutOrNull(remainingMs) {
                                awaitPointerEvent()
                            }
                            if (event == null) {
                                peekStarted = true
                                onStartPeek()
                                break
                            }

                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                            if (!change.pressed) return@awaitEachGesture

                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y
                            if (hypot(totalDx, totalDy) > touchSlop) {
                                dragging = true
                                change.consume()
                                onDragBy(totalDx, totalDy)
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (dragging) {
                                val delta = change.positionChange()
                                change.consume()
                                onDragBy(delta.x, delta.y)
                            }
                        }
                    } finally {
                        if (peekStarted) {
                            onEndPeek()
                        }
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = "سحب الزر",
                    tint = iconColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
                Icon(
                    imageVector = if (isPeeking) Icons.Rounded.Visibility else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isPeeking) "كشف مؤقت…" else "اضغط مطولاً للمعاينة",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
            if (isPeeking) {
                LinearProgressIndicator(
                    progress = { peekProgressFraction.coerceIn(0f, 1f) },
                    color = MaterialTheme.colorScheme.onPrimary,
                    trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
                    modifier = Modifier
                        .width(120.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}
