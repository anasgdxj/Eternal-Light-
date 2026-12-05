package com.example.ui.components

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
        initialValue = 0.42f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_breath"
    )

    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f),
        label = "card_press_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) {
            noorColors.goldPrimary.copy(alpha = borderBreath)
        } else {
            noorColors.glassBorder
        },
        animationSpec = tween(280),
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
        border = BorderStroke(if (highlighted) 1.35.dp else 0.95.dp, borderColor),
        tonalElevation = if (noorColors.isSacredNight) 3.dp else 5.dp,
        shadowElevation = if (noorColors.isSacredNight) 2.dp else 4.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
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
                    contentDescription = if (isLive) "كتم الصوت المحيطي" else "تشغيل الصوت المحيطي الهادئ",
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
                        text = if (isLive) soundState.soundscape.titleArabic else "صوت هادئ",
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
                        contentDescription = "تبديل المشهد الصوتي",
                        tint = noorColors.goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "تبديل",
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
                fontWeight = FontWeight.SemiBold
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
                contentDescription = "تبديل إضاءة المشهد",
                tint = noorColors.goldPrimary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = lightingMode.arabicLabel,
                style = MaterialTheme.typography.labelLarge,
                color = noorColors.textPrimary
            )
        }
    }
}
