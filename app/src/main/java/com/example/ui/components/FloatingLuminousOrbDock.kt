package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.NoorIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalNoorColors

data class LuminousRealmDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

/**
 * Floating luminous portal/orb switcher replacing any rigid Bottom Nav Bar or Navigation Rail.
 * Supports tap-to-unfold all realms with spring physics AND quick horizontal swipe on the orb to step realms.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingLuminousOrbDock(
    destinations: List<LuminousRealmDestination>,
    currentRoute: String,
    onNavigateRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val activeDest = remember(destinations, currentRoute) {
        destinations.firstOrNull { it.route == currentRoute } ?: destinations.first()
    }
    val activeLabel = stringResource(activeDest.labelRes)

    val infinite = rememberInfiniteTransition(label = "orb_dock_breath")
    val haloBreath by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_halo"
    )
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_ring_angle"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.84f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f)
                )) togetherWith (fadeOut(tween(160)) + scaleOut(targetScale = 0.88f))
            },
            label = "luminous_orb_expand"
        ) { isExpanded ->
            if (!isExpanded) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(86.dp)) {
                        val r = size.minDimension * 0.42f * haloBreath
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(noorColors.goldPrimary.copy(alpha = 0.30f), Color.Transparent)
                            ),
                            radius = r * 1.25f
                        )
                        drawCircle(
                            color = noorColors.goldPrimary.copy(alpha = 0.35f),
                            radius = r,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = noorColors.glassSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.3.dp, noorColors.goldPrimary.copy(alpha = 0.62f)),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .pointerInput(currentRoute, destinations) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (kotlin.math.abs(dragAccum) > 65f) {
                                            val currentIndex = destinations.indexOfFirst { it.route == currentRoute }
                                                .coerceAtLeast(0)
                                            val delta = if (dragAccum > 0) 1 else -1
                                            val nextIdx = (currentIndex + delta + destinations.size) % destinations.size
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onNavigateRoute(destinations[nextIdx].route)
                                        }
                                        dragAccum = 0f
                                    },
                                    onDragCancel = { dragAccum = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragAccum += dragAmount
                                    }
                                )
                            }
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expanded = true
                            }
                            .testTag("floating_portal_orb")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = activeDest.icon,
                                contentDescription = stringResource(R.string.orb_dock_active_content_desc, activeLabel),
                                tint = noorColors.goldPrimary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = (ringAngle % 360f) * 0.02f }
                            )
                            Text(
                                text = activeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = noorColors.textPrimary
                            )
                            Icon(
                                imageVector = NoorIcons.AsmaStar,
                                contentDescription = null,
                                tint = noorColors.emeraldAccent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = noorColors.glassSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.3.dp, noorColors.goldPrimary.copy(alpha = 0.58f)),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("floating_portal_expanded_menu")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.orb_dock_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.goldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { expanded = false },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("close_portal_orb_menu")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.orb_dock_collapse),
                                    tint = noorColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            destinations.forEach { dest ->
                                val selected = dest.route == currentRoute
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) {
                                        noorColors.goldPrimary
                                    } else {
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) noorColors.goldPrimary else noorColors.glassBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            expanded = false
                                            onNavigateRoute(dest.route)
                                        }
                                        .testTag("orb_dest_${dest.route}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = stringResource(dest.labelRes),
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else noorColors.goldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else noorColors.textPrimary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
