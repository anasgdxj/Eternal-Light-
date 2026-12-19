package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AmbientSoundState
import com.example.domain.engine.SmartHapticEngine
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.AnasqorPhysics
import com.example.ui.theme.LiquidGlassBackdropBox
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorLightingMode
import com.example.ui.theme.liquidGlassSurface

@Composable
fun NoorAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    LivingRealmCanvas(modifier = modifier, content = content)
}

/**
 * Clean Tier-2 Quiet Structural Surface with hairline stroke and subtle tactile press scale.
 * Prevents visual fatigue by reserving heavy Liquid Glass blur strictly for Tier-1 Hero surfaces.
 */
@Composable
fun NoorQuietCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 16.dp,
    contentPadding: Dp = 16.dp,
    containerColor: Color = LocalNoorColors.current.quietSurface,
    borderColor: Color = LocalNoorColors.current.quietBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    val noorColors = LocalNoorColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = AnasqorPhysics.TactilePressSpring,
        label = "quiet_card_scale"
    )

    val cardShape = RoundedCornerShape(cornerRadius)
    val clickModifier = if (onClick != null) {
        Modifier
            .clip(cardShape)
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
        shape = cardShape,
        color = containerColor,
        border = BorderStroke(0.65.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = if (noorColors.isSacredNight) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SanctuaryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    highlighted: Boolean = false,
    cornerRadius: Dp = 16.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val noorColors = LocalNoorColors.current
    if (!highlighted) {
        NoorQuietCard(
            modifier = modifier,
            onClick = onClick,
            cornerRadius = cornerRadius,
            contentPadding = contentPadding,
            content = content
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.982f else 1f,
        animationSpec = AnasqorPhysics.TactilePressSpring,
        label = "card_press_scale"
    )

    val cardShape = RoundedCornerShape(cornerRadius)
    val clickModifier = if (onClick != null) {
        Modifier
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = noorColors.goldPrimary),
                onClick = onClick
            )
    } else {
        Modifier
    }

    LiquidGlassBackdropBox(
        isDark = noorColors.isSacredNight,
        baseSurface = MaterialTheme.colorScheme.surface,
        accentColor = noorColors.goldPrimary,
        shape = cardShape,
        borderWidth = 1.dp,
        elevation = 8.dp,
        highlighted = true,
        enableHoverLift = onClick != null,
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(clickModifier)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GroupedSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = noorColors.textPrimary,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
fun GroupedSettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val noorColors = LocalNoorColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = noorColors.quietSurface,
        border = BorderStroke(0.65.dp, noorColors.quietBorder),
        shadowElevation = if (noorColors.isSacredNight) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun GroupedHairlineDivider(
    insetStart: Dp = 16.dp
) {
    val noorColors = LocalNoorColors.current
    HorizontalDivider(
        modifier = Modifier.padding(start = insetStart),
        thickness = 0.6.dp,
        color = noorColors.subtleDivider
    )
}

@Composable
fun GroupedSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    valueText: String? = null,
    icon: ImageVector? = null,
    showChevron: Boolean = false,
    accentValue: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val noorColors = LocalNoorColors.current
    val baseModifier = modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
        .padding(horizontal = 16.dp, vertical = 14.dp)

    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = noorColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = noorColors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.textSecondary
                )
            }
        }
        if (!valueText.isNullOrBlank()) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (accentValue) FontWeight.SemiBold else FontWeight.Normal,
                color = if (accentValue) noorColors.goldPrimary else noorColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            trailingContent()
        } else if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = noorColors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun GroupedSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    switchTestTag: String? = null
) {
    val noorColors = LocalNoorColors.current
    GroupedSettingRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        onClick = { onCheckedChange(!checked) },
        modifier = modifier,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = noorColors.goldPrimary,
                    uncheckedThumbColor = noorColors.textSecondary,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = noorColors.glassBorder
                ),
                modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
            )
        }
    )
}

@Composable
fun EditorialSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "seg_option"
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val containerColor by animateColorAsState(
                targetValue = if (selected) noorColors.goldPrimary else Color.Transparent,
                animationSpec = tween(180),
                label = "seg_ctrl_bg_$index"
            )
            val labelColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else noorColors.textSecondary,
                animationSpec = tween(180),
                label = "seg_ctrl_fg_$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerColor)
                    .clickable {
                        if (!selected) SmartHapticEngine.triggerUiTick(context)
                        onSelect(index)
                    }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("${testTagPrefix}_$index"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun EditorialLoadingState(
    message: String? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    SanctuaryCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = noorColors.goldPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = message ?: strings.loadingDefault,
                style = MaterialTheme.typography.bodyMedium,
                color = noorColors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EditorialEmptyState(
    title: String,
    subtitle: String? = null,
    icon: ImageVector = Icons.Rounded.Inbox,
    modifier: Modifier = Modifier
) {
    val noorColors = LocalNoorColors.current
    SanctuaryCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = noorColors.textSecondary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = noorColors.textPrimary,
                textAlign = TextAlign.Center
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = noorColors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun EditorialErrorState(
    title: String,
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val noorColors = LocalNoorColors.current
    SanctuaryCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = noorColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = noorColors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = noorColors.goldPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(strings.retry, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun NoorSegmentedTabs(
    tabs: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "noor_tab"
) {
    val noorColors = LocalNoorColors.current
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, noorColors.subtleDivider),
        shadowElevation = 0.dp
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
                    animationSpec = tween(180),
                    label = "seg_tab_bg_$index"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else noorColors.textSecondary,
                    animationSpec = tween(180),
                    label = "seg_tab_fg_$index"
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (!selected) SmartHapticEngine.triggerUiTick(context)
                            onSelectTab(index)
                        }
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

@Composable
fun NoorCircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    strokeWidth: Dp = 5.dp,
    accentColor: Color = LocalNoorColors.current.goldPrimary,
    secondaryColor: Color = LocalNoorColors.current.goldSoft,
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
                    color = accentColor,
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
        cornerRadius = 16.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.12f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            if (!trailingBadge.isNullOrBlank()) {
                LuminousPillBadge(
                    text = trailingBadge,
                    containerColor = accentColor.copy(alpha = 0.12f),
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
    val strings = LocalAppStrings.current
    val isLive = !soundState.isMuted

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleMute)
                .testTag("ambient_sound_mute_toggle"),
            shape = RoundedCornerShape(12.dp),
            color = if (isLive) noorColors.goldPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                0.75.dp,
                if (isLive) noorColors.goldPrimary else noorColors.glassBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compact) 11.dp else 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isLive) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = strings.quietAmbientTitle,
                    tint = if (isLive) noorColors.goldPrimary else noorColors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                if (!compact) {
                    Text(
                        text = if (isLive) strings.soundscapeTitle(soundState.soundscape) else strings.quietSoundLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isLive) noorColors.goldPrimary else noorColors.textPrimary
                    )
                }
            }
        }

        if (onCycleSoundscape != null && isLive) {
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCycleSoundscape)
                    .testTag("ambient_soundscape_cycle"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, noorColors.glassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = strings.cycleAmbientButton,
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.cycleSoundLabel,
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
    containerColor: Color = LocalNoorColors.current.goldPrimary.copy(alpha = 0.12f),
    contentColor: Color = LocalNoorColors.current.goldPrimary
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(0.6.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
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
    val strings = LocalAppStrings.current
    val icon = when (lightingMode) {
        NoorLightingMode.SACRED_NIGHT -> Icons.Rounded.NightsStay
        NoorLightingMode.MORNING_LIGHT -> Icons.Rounded.WbSunny
        NoorLightingMode.AUTO_TIME -> Icons.Rounded.Brightness4
    }
    val displayLabel = if (lightingMode == NoorLightingMode.AUTO_TIME) {
        strings.skyMoodLabel(noorColors.skyMood)
    } else {
        strings.lightingModeLabel(lightingMode)
    }
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .liquidGlassSurface(
                isDark = noorColors.isSacredNight,
                baseSurface = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                borderWidth = 0.75.dp,
                elevation = 4.dp,
                interactionSource = interactionSource,
                accentColor = noorColors.goldPrimary,
                enableHoverLift = true
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = noorColors.goldPrimary),
                onClick = onCycleMode
            )
            .testTag("theme_mode_toggle")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = strings.lightingModeLabel(lightingMode),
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
