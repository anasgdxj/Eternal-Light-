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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import com.example.domain.engine.SmartHapticEngine
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AnasqorPhysics
import com.example.ui.theme.LiquidGlassBackdropBox
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.liquidGlassSurface

data class LuminousRealmDestination(
    val route: String,
    val labelArabic: String,
    val icon: ImageVector,
    val realmGroup: String? = null
)

/**
 * Floating Liquid Glass Capsule Tab Bar (4 primary destinations + expandable grouped realms sheet)
 * with high-contrast active pill tokens, spring feedback, swipe switching, and full RTL support.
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
                    initialScale = 0.94f,
                    animationSpec = AnasqorPhysics.SnappySpring
                )) togetherWith (fadeOut(tween(130)) + scaleOut(targetScale = 0.96f))
            },
            label = "ios_capsule_dock"
        ) { isExpanded ->
            if (!isExpanded) {
                LiquidGlassBackdropBox(
                    isDark = noorColors.isSacredNight,
                    baseSurface = MaterialTheme.colorScheme.surface,
                    accentColor = noorColors.goldPrimary,
                    shape = CircleShape,
                    borderWidth = 0.85.dp,
                    elevation = 10.dp,
                    restBlurRadius = 18.dp,
                    hoverBlurRadius = 26.dp,
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                LiquidGlassBackdropBox(
                    isDark = noorColors.isSacredNight,
                    baseSurface = MaterialTheme.colorScheme.surface,
                    accentColor = noorColors.goldPrimary,
                    shape = RoundedCornerShape(24.dp),
                    borderWidth = 0.85.dp,
                    elevation = 12.dp,
                    restBlurRadius = 20.dp,
                    hoverBlurRadius = 28.dp,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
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
                                text = strings.realmsDrawerTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = noorColors.textPrimary,
                                fontWeight = FontWeight.Bold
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

                        val grouped = destinations.groupBy { it.realmGroup.orEmpty() }
                        if (grouped.size > 1 && grouped.keys.any { it.isNotBlank() }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                grouped.forEach { (groupTitle, itemsInGroup) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (groupTitle.isNotBlank()) {
                                            Text(
                                                text = groupTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = noorColors.goldPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            itemsInGroup.forEach { dest ->
                                                val selected = dest.route == currentRoute
                                                ExpandedRealmChip(
                                                    dest = dest,
                                                    selected = selected,
                                                    onClick = {
                                                        SmartHapticEngine.triggerSelectionClick(context)
                                                        expanded = false
                                                        onNavigateRoute(dest.route)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                destinations.forEach { dest ->
                                    ExpandedRealmChip(
                                        dest = dest,
                                        selected = dest.route == currentRoute,
                                        onClick = {
                                            SmartHapticEngine.triggerSelectionClick(context)
                                            expanded = false
                                            onNavigateRoute(dest.route)
                                        }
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

/**
 * Adaptive vertical NavigationRail for Expanded screens (tablets, desktop windows, landscape foldables).
 */
@Composable
fun NoorAdaptiveNavigationRail(
    destinations: List<LuminousRealmDestination>,
    currentRoute: String,
    onNavigateRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(108.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 14.dp, horizontal = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = noorColors.quietSurface,
        border = BorderStroke(0.75.dp, noorColors.quietBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            destinations.forEach { dest ->
                val selected = dest.route == currentRoute
                CapsuleDockTabItem(
                    label = dest.labelArabic,
                    icon = dest.icon,
                    selected = selected,
                    onClick = {
                        SmartHapticEngine.triggerUiTick(context)
                        onNavigateRoute(dest.route)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rail_tab_${dest.route}")
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ExpandedRealmChip(
    dest: LuminousRealmDestination,
    selected: Boolean,
    onClick: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val chipShape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .liquidGlassSurface(
                isDark = noorColors.isSacredNight,
                baseSurface = if (selected) noorColors.activePillContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = chipShape,
                borderWidth = 0.75.dp,
                elevation = if (selected) 5.dp else 1.dp,
                interactionSource = interactionSource,
                accentColor = noorColors.goldPrimary,
                highlighted = selected,
                enableHoverLift = true
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = noorColors.goldPrimary),
                onClick = onClick
            )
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
                tint = if (selected) noorColors.activePillContent else noorColors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = dest.labelArabic,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) noorColors.activePillContent else noorColors.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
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
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val pillColor by animateColorAsState(
        targetValue = when {
            selected -> noorColors.activePillContainer
            isHovered -> noorColors.goldPrimary.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        animationSpec = tween(180),
        label = "dock_pill_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            selected -> noorColors.activePillContent
            isHovered -> noorColors.textPrimary
            else -> noorColors.textSecondary
        },
        animationSpec = tween(180),
        label = "dock_pill_fg"
    )
    val itemScale by animateFloatAsState(
        targetValue = when {
            selected -> 1f
            isHovered -> 1.03f
            else -> 0.97f
        },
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
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = noorColors.goldPrimary),
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 7.dp),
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
            style = MaterialTheme.typography.labelSmall,
            color = contentTint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
