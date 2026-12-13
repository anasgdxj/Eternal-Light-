package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.SmartHapticEngine
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AnasqorPhysics
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.anasqorTranslucentChromeBackground
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

data class LuminousRealmDestination(
    val route: String,
    val labelArabic: String,
    val icon: ImageVector
)

/**
 * Apple HIG Floating Translucent Capsule Tab Bar (4 primary tabs: Today, Quran, Dhikr, More)
 * with spring selection highlights, Taptic ticks, swipe-switching, and a compact all-realms sheet.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalHazeApi::class)
@Composable
fun FloatingLuminousOrbDock(
    destinations: List<LuminousRealmDestination>,
    currentRoute: String,
    onNavigateRoute: (String) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    var expanded by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val primaryRoutes = remember(destinations) {
        destinations.take(3)
    }
    val moreLabel = if (strings.language == AppLanguage.AR) "المزيد" else "More"
    val isMoreSelected = primaryRoutes.none { it.route == currentRoute }
    val chromeBackground = Color.Transparent
    val glassStyle = remember(noorColors.isSacredNight) {
        GlassStyle.regular.then {
            tint(
                if (noorColors.isSacredNight) Color(0xB31A1D23)
                else Color(0xAFFFFFFF)
            )
            specularIntensity(0.78f)
            ambientResponse(0.58f)
            shape(CircleShape)
        }
    }
    val expandedGlassStyle = remember(noorColors.isSacredNight) {
        glassStyle.then { shape(RoundedCornerShape(24.dp)) }
    }
    val glassBorder = if (noorColors.isSacredNight) {
        Color.White.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = AnasqorPhysics.SnappySpring
                )) togetherWith (fadeOut(tween(130)) + scaleOut(targetScale = 0.94f))
            },
            label = "ios_capsule_dock"
        ) { isExpanded ->
            if (!isExpanded) {
                Surface(
                    shape = CircleShape,
                    color = chromeBackground,
                    border = BorderStroke(0.8.dp, glassBorder),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .hazeGlass(input = HazeInput.Sources(state = hazeState), style = glassStyle)
                        .pointerInput(currentRoute, primaryRoutes, layoutDirection) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (kotlin.math.abs(dragAccum) > 64f && primaryRoutes.isNotEmpty()) {
                                        val dirSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
                                        val idx = primaryRoutes.indexOfFirst { it.route == currentRoute }
                                        val nextIdx = if (idx < 0) {
                                            0
                                        } else {
                                            val delta = if (dragAccum > 0) -dirSign else dirSign
                                            (idx + delta + primaryRoutes.size) % primaryRoutes.size
                                        }
                                        SmartHapticEngine.triggerUiTick(context)
                                        onNavigateRoute(primaryRoutes[nextIdx].route)
                                    }
                                    dragAccum = 0f
                                },
                                onDragCancel = { dragAccum = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragAccum += dragAmount
                                }
                            )
                        }
                        .testTag("floating_portal_orb")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        primaryRoutes.forEach { dest ->
                            val selected = dest.route == currentRoute
                            CapsuleDockTabItem(
                                label = dest.labelArabic,
                                icon = dest.icon,
                                selected = selected,
                                onClick = {
                                    SmartHapticEngine.triggerUiTick(context)
                                    expanded = false
                                    onNavigateRoute(dest.route)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("orb_tab_${dest.route}")
                            )
                        }
                        CapsuleDockTabItem(
                            label = moreLabel,
                            icon = Icons.Rounded.GridView,
                            selected = isMoreSelected,
                            onClick = {
                                SmartHapticEngine.triggerUiTick(context)
                                expanded = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("orb_tab_more")
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = chromeBackground,
                    border = BorderStroke(0.85.dp, glassBorder),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .hazeGlass(input = HazeInput.Sources(state = hazeState), style = expandedGlassStyle)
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
                                text = strings.realmsDrawerTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = noorColors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                onClick = {
                                    SmartHapticEngine.triggerUiTick(context)
                                    expanded = false
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("close_portal_orb_menu")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.closeNavigationMenu,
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
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        noorColors.goldPrimary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    },
                                    border = BorderStroke(
                                        0.5.dp,
                                        if (selected) noorColors.goldPrimary else noorColors.subtleDivider
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            SmartHapticEngine.triggerSelectionClick(context)
                                            expanded = false
                                            onNavigateRoute(dest.route)
                                        }
                                        .testTag("orb_dest_${dest.route}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = dest.labelArabic,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else noorColors.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = dest.labelArabic,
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

@Composable
private fun CapsuleDockTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val pillColor by animateColorAsState(
        targetValue = if (selected) noorColors.goldPrimary.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(180),
        label = "dock_pill_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) noorColors.goldPrimary else noorColors.textSecondary,
        animationSpec = tween(180),
        label = "dock_pill_fg"
    )
    val itemScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.96f,
        animationSpec = AnasqorPhysics.SnappySpring,
        label = "dock_item_scale"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            }
            .clip(CircleShape)
            .background(pillColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = contentTint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
