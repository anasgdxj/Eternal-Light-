package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode

@Composable
fun NoorAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    LivingRealmCanvas(modifier = modifier, content = content)
}

@Composable
fun SanctuaryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    cornerRadius: Dp = 26.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val noorColors = LocalNoorColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val infinite = rememberInfiniteTransition(label = "card_shimmer")
    val borderBreath by infinite.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_breath"
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 380f),
        label = "card_press_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) {
            noorColors.goldPrimary.copy(alpha = borderBreath)
        } else {
            noorColors.glassBorder
        },
        animationSpec = tween(260),
        label = "card_border"
    )

    val clickModifier = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = noorColors.goldPrimary),
                onClick = onClick
            )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(clickModifier),
        shape = RoundedCornerShape(cornerRadius),
        color = noorColors.glassSurface,
        border = BorderStroke(if (highlighted) 1.2.dp else 0.75.dp, borderColor),
        tonalElevation = if (noorColors.isSacredNight) 2.dp else 4.dp,
        shadowElevation = if (noorColors.isSacredNight) 1.dp else 3.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

/**
 * Sleek segmented tab switcher used across unified spiritual hubs
 * (e.g., Prayer+Lunar, Dhikr+Adhkar+Island+Mihrab, Knowledge+Asma, Journal+Khatmah).
 */
@Composable
fun NoorSegmentedTabs(
    tabs: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "noor_tab"
) {
    val noorColors = LocalNoorColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = noorColors.glassSurface,
        border = BorderStroke(0.75.dp, noorColors.glassBorder)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(tabs) { index, (label, icon) ->
                val selected = index == selectedIndex
                val bgColor by animateColorAsState(
                    targetValue = if (selected) noorColors.goldPrimary else Color.Transparent,
                    animationSpec = tween(220),
                    label = "seg_tab_bg_$index"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else noorColors.textSecondary,
                    animationSpec = tween(220),
                    label = "seg_tab_fg_$index"
                )
                Surface(
                    shape = CircleShape,
                    color = bgColor,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onSelectTab(index) }
                        .testTag("${testTagPrefix}_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Glowing circular progress indicator with custom center content.
 */
@Composable
fun NoorCircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    strokeWidth: Dp = 6.dp,
    accentColor: Color = LocalNoorColors.current.goldPrimary,
    secondaryColor: Color = LocalNoorColors.current.emeraldAccent,
    centerContent: @Composable BoxScope.() -> Unit
) {
    val noorColors = LocalNoorColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "ring_progress"
    )
    val trackColor = noorColors.subtleDivider

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentColor, secondaryColor, accentColor)),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

/**
 * Airy Bento tile for Portal & Dashboard highlights without heavy visual clutter.
 */
@Composable
fun NoorBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    trailingBadge: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(
        onClick = onClick,
        highlighted = highlighted,
        cornerRadius = 24.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.16f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (!trailingBadge.isNullOrBlank()) {
                LuminousPillBadge(
                    text = trailingBadge,
                    containerColor = accentColor.copy(alpha = 0.14f),
                    contentColor = accentColor
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = noorColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = noorColors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (content != null) {
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun AmbientSoundControlPill(
    soundState: AmbientSoundState,
    onToggleMute: () -> Unit,
    onCycleSoundscape: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val isLive = !soundState.isMuted
    val infinite = rememberInfiniteTransition(label = "sound_pill_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sound_wave_pulse"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onToggleMute)
                .testTag("ambient_sound_mute_toggle"),
            shape = CircleShape,
            color = if (isLive) noorColors.emeraldSoftContainer.copy(alpha = 0.85f) else noorColors.glassSurface,
            border = BorderStroke(
                1.dp,
                if (isLive) noorColors.emeraldAccent.copy(alpha = 0.6f) else noorColors.glassBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compact) 11.dp else 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isLive) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = if (isLive) stringResource(R.string.ambient_mute_content_desc) else stringResource(R.string.ambient_unmute_content_desc),
                    tint = if (isLive) noorColors.emeraldAccent else noorColors.textSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            if (isLive) {
                                scaleX = pulse
                                scaleY = pulse
                            }
                        }
                )
                if (!compact) {
                    Text(
                        text = if (isLive) soundState.soundscape.titleArabic else stringResource(R.string.ambient_quiet_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isLive) noorColors.emeraldAccent else noorColors.textPrimary
                    )
                }
            }
        }

        if (onCycleSoundscape != null && isLive) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onCycleSoundscape)
                    .testTag("ambient_soundscape_cycle"),
                shape = CircleShape,
                color = noorColors.glassSurface,
                border = BorderStroke(1.dp, noorColors.glassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = stringResource(R.string.ambient_cycle_content_desc),
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.ambient_cycle_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = noorColors.goldPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun LuminousPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = LocalNoorColors.current.goldPrimary.copy(alpha = 0.14f),
    contentColor: Color = LocalNoorColors.current.goldPrimary
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(0.75.dp, contentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ArabicSectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val noorColors = LocalNoorColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = noorColors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = noorColors.textSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun ThemeModeToggleChip(
    lightingMode: NoorLightingMode,
    onCycleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    val icon = when (lightingMode) {
        NoorLightingMode.SACRED_NIGHT -> Icons.Rounded.NightsStay
        NoorLightingMode.MORNING_LIGHT -> Icons.Rounded.WbSunny
        NoorLightingMode.AUTO_TIME -> Icons.Rounded.Brightness4
    }
    val displayLabel = if (lightingMode == NoorLightingMode.AUTO_TIME) {
        noorColors.skyMood.arabicLabel
    } else {
        lightingMode.arabicLabel
    }
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onCycleMode)
            .testTag("theme_mode_toggle"),
        shape = CircleShape,
        color = noorColors.glassSurface,
        border = BorderStroke(1.dp, noorColors.glassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(R.string.ambient_lighting_content_desc),
                tint = noorColors.goldPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = displayLabel,
                style = MaterialTheme.typography.labelLarge,
                color = noorColors.textPrimary
            )
        }
    }
}
