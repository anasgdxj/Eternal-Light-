package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.util.Calendar

enum class NoorLightingMode(val arabicLabel: String) {
    SACRED_NIGHT("الليل القدسي"),
    MORNING_LIGHT("النور الصباحي"),
    AUTO_TIME("تلقائي حسب الوقت")
}

@Immutable
data class NoorExtendedColors(
    val isSacredNight: Boolean,
    val goldPrimary: Color,
    val goldSoft: Color,
    val emeraldAccent: Color,
    val emeraldSoftContainer: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val haloGlow: Color,
    val subtleDivider: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val LocalNoorColors = staticCompositionLocalOf {
    NoorExtendedColors(
        isSacredNight = true,
        goldPrimary = NightGoldPrimary,
        goldSoft = NightGoldSoft,
        emeraldAccent = NightEmerald,
        emeraldSoftContainer = NightEmeraldContainer,
        glassSurface = NightGlassSurface,
        glassBorder = NightGlassBorder,
        haloGlow = NightHaloGlow,
        subtleDivider = NightDivider,
        textPrimary = NightTextPrimary,
        textSecondary = NightTextSecondary
    )
}

private val SacredNightColorScheme = darkColorScheme(
    primary = NightGoldPrimary,
    onPrimary = NightBackground,
    primaryContainer = Color(0xFF2B2414),
    onPrimaryContainer = NightGoldSoft,
    secondary = NightEmerald,
    onSecondary = NightBackground,
    secondaryContainer = NightEmeraldContainer,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = NightGoldSoft,
    onTertiary = NightBackground,
    background = NightBackground,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainer = NightSurfaceContainer,
    outline = NightGlassBorder,
    outlineVariant = NightDivider,
    error = NightError,
    onError = NightBackground
)

private val MorningLightColorScheme = lightColorScheme(
    primary = DawnGoldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3E4C2),
    onPrimaryContainer = Color(0xFF3E2B05),
    secondary = DawnEmerald,
    onSecondary = Color.White,
    secondaryContainer = DawnEmeraldContainer,
    onSecondaryContainer = Color(0xFF093B2A),
    tertiary = DawnGoldSoft,
    onTertiary = Color.White,
    background = DawnBackground,
    onBackground = DawnTextPrimary,
    surface = DawnSurface,
    onSurface = DawnTextPrimary,
    surfaceVariant = DawnSurfaceVariant,
    onSurfaceVariant = DawnTextSecondary,
    surfaceContainer = DawnSurfaceContainer,
    outline = DawnGlassBorder,
    outlineVariant = DawnDivider,
    error = DawnError,
    onError = Color.White
)

private val NoorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

fun resolveIsSacredNight(mode: NoorLightingMode): Boolean {
    return when (mode) {
        NoorLightingMode.SACRED_NIGHT -> true
        NoorLightingMode.MORNING_LIGHT -> false
        NoorLightingMode.AUTO_TIME -> {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            hour < 6 || hour >= 18
        }
    }
}

@Composable
fun NoorAlAbadTheme(
    lightingMode: NoorLightingMode = NoorLightingMode.SACRED_NIGHT,
    content: @Composable () -> Unit
) {
    val isNight = resolveIsSacredNight(lightingMode)
    val colorScheme = if (isNight) SacredNightColorScheme else MorningLightColorScheme
    val extendedColors = if (isNight) {
        NoorExtendedColors(
            isSacredNight = true,
            goldPrimary = NightGoldPrimary,
            goldSoft = NightGoldSoft,
            emeraldAccent = NightEmerald,
            emeraldSoftContainer = NightEmeraldContainer,
            glassSurface = NightGlassSurface,
            glassBorder = NightGlassBorder,
            haloGlow = NightHaloGlow,
            subtleDivider = NightDivider,
            textPrimary = NightTextPrimary,
            textSecondary = NightTextSecondary
        )
    } else {
        NoorExtendedColors(
            isSacredNight = false,
            goldPrimary = DawnGoldPrimary,
            goldSoft = DawnGoldSoft,
            emeraldAccent = DawnEmerald,
            emeraldSoftContainer = DawnEmeraldContainer,
            glassSurface = DawnGlassSurface,
            glassBorder = DawnGlassBorder,
            haloGlow = DawnHaloGlow,
            subtleDivider = DawnDivider,
            textPrimary = DawnTextPrimary,
            textSecondary = DawnTextSecondary
        )
    }

    CompositionLocalProvider(
        LocalNoorColors provides extendedColors,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoorTypography,
            shapes = NoorShapes,
            content = content
        )
    }
}
