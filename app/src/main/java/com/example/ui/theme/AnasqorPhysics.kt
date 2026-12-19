package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Unified iOS-inspired spring physics, translucent chrome surfaces, and collapsing
 * large-title scaffolding for ANASQOR.
 */
object AnasqorPhysics {
    val StandardSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 380f
    )

    val SnappySpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 460f
    )

    val TactilePressSpring = spring<Float>(
        dampingRatio = 0.74f,
        stiffness = 500f
    )

    val DockIndicatorSpring = spring<Dp>(
        dampingRatio = 0.78f,
        stiffness = 420f
    )

    val PushOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.88f,
        stiffness = 390f
    )

    val SheetDetentSpring = spring<IntOffset>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMediumLow
    )
}

@Composable
fun rememberIsHeaderCollapsed(
    listState: LazyListState,
    thresholdPx: Int = 72
): Boolean {
    val collapsed by remember(listState, thresholdPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx
        }
    }
    return collapsed
}

@Composable
fun rememberScrollHideDock(listState: LazyListState): Boolean {
    var previousIndex = remember { listState.firstVisibleItemIndex }
    var previousOffset = remember { listState.firstVisibleItemScrollOffset }
    val shouldHide by remember(listState) {
        derivedStateOf {
            val idx = listState.firstVisibleItemIndex
            val off = listState.firstVisibleItemScrollOffset
            val scrollingDown = when {
                idx > previousIndex -> true
                idx < previousIndex -> false
                else -> off - previousOffset > 18
            }
            val atTop = idx == 0 && off < 32
            previousIndex = idx
            previousOffset = off
            !atTop && scrollingDown
        }
    }
    return shouldHide
}

@Composable
fun anasqorTranslucentChromeBackground(
    isDark: Boolean,
    baseSurface: Color = MaterialTheme.colorScheme.surface
): Color = baseSurface.copy(alpha = if (isDark) 0.90f else 0.93f)



/**
 * Apple HIG Collapsing Large Title Block placed as item 0 inside a scrollable list.
 * Smoothly shrinks & fades as the user scrolls down while [AnasqorStickyTopBar] reveals.
 */
@Composable
fun AnasqorLargeTitleHeader(
    title: String,
    subtitle: String? = null,
    isCollapsed: Boolean,
    modifier: Modifier = Modifier,
    trailingActions: (@Composable RowScope.() -> Unit)? = null
) {
    val noorColors = LocalNoorColors.current
    val titleScale by animateFloatAsState(
        targetValue = if (isCollapsed) 0.94f else 1f,
        animationSpec = AnasqorPhysics.StandardSpring,
        label = "large_title_scale"
    )
    val titleAlpha by animateFloatAsState(
        targetValue = if (isCollapsed) 0.15f else 1f,
        animationSpec = tween(180),
        label = "large_title_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = titleScale
                scaleY = titleScale
                alpha = titleAlpha
            },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = noorColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailingActions != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    content = trailingActions
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Translucent Sticky Navigation Header shown automatically once a screen scrolls past
 * its large title, mirroring iOS UINavigationBar inline appearance.
 */
@Composable
fun AnasqorStickyCollapsedBar(
    title: String,
    visible: Boolean,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val noorColors = LocalNoorColors.current
    val chromeBg = anasqorTranslucentChromeBackground(
        isDark = noorColors.isSacredNight,
        baseSurface = MaterialTheme.colorScheme.background
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(190)),
        exit = fadeOut(tween(150)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Optical frosted underlayer (API 31+ RenderEffect blur behind text/icons)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .anasqorBackdropBlur(radius = 18.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                chromeBg.copy(alpha = 0.92f),
                                chromeBg.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (leadingContent != null) {
                        Box(modifier = Modifier.align(Alignment.CenterStart)) {
                            leadingContent()
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 48.dp)
                    )
                    if (trailingContent != null) {
                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            content = trailingContent
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = Color.Transparent,
                        modifier = Modifier.background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    noorColors.goldPrimary.copy(alpha = 0.36f),
                                    Color.White.copy(alpha = if (noorColors.isSacredNight) 0.24f else 0.65f),
                                    noorColors.goldPrimary.copy(alpha = 0.36f),
                                    Color.Transparent
                                )
                            )
                        )
                    )
                }
            }
        }
    }
}
