package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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

enum class NoorSkyMood(val arabicLabel: String, val isDark: Boolean) {
    FAJR_DAWN("فجرٌ وسكينة", true),
    MORNING_LIGHT("ضحى النور", false),
    ASR_AMBER("أصيلٌ دافئ", false),
    MAGHRIB_DUSK("شفقُ الغروب", true),
    SACRED_NIGHT("الليل القدسي", true)
}

@Immutable
data class NoorExtendedColors(
    val isSacredNight: Boolean,
    val skyMood: NoorSkyMood,
    val skyTop: Color,
    val skyHorizon: Color,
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
        skyMood = NoorSkyMood.SACRED_NIGHT,
        skyTop = NightBackground,
        skyHorizon = NightSkyHorizon,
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

private val FajrDawnColorScheme = darkColorScheme(
    primary = FajrGoldPrimary,
    onPrimary = FajrBackground,
    primaryContainer = Color(0xFF33264D),
    onPrimaryContainer = FajrGoldSoft,
    secondary = FajrEmerald,
    onSecondary = FajrBackground,
    secondaryContainer = FajrEmeraldContainer,
    onSecondaryContainer = Color(0xFFB5F7DF),
    tertiary = FajrGoldSoft,
    onTertiary = FajrBackground,
    background = FajrBackground,
    onBackground = FajrTextPrimary,
    surface = FajrSurface,
    onSurface = FajrTextPrimary,
    surfaceVariant = FajrSurfaceVariant,
    onSurfaceVariant = FajrTextSecondary,
    surfaceContainer = FajrSurfaceContainer,
    outline = FajrGlassBorder,
    outlineVariant = FajrDivider,
    error = NightError,
    onError = FajrBackground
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

private val AsrAmberColorScheme = lightColorScheme(
    primary = AsrGoldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3DEC0),
    onPrimaryContainer = Color(0xFF3E2405),
    secondary = AsrEmerald,
    onSecondary = Color.White,
    secondaryContainer = AsrEmeraldContainer,
    onSecondaryContainer = Color(0xFF0D3A2B),
    tertiary = AsrGoldSoft,
    onTertiary = Color.White,
    background = AsrBackground,
    onBackground = AsrTextPrimary,
    surface = AsrSurface,
    onSurface = AsrTextPrimary,
    surfaceVariant = AsrSurfaceVariant,
    onSurfaceVariant = AsrTextSecondary,
    surfaceContainer = AsrSurfaceContainer,
    outline = AsrGlassBorder,
    outlineVariant = AsrDivider,
    error = DawnError,
    onError = Color.White
)

private val MaghribDuskColorScheme = darkColorScheme(
    primary = MaghribGoldPrimary,
    onPrimary = MaghribBackground,
    primaryContainer = Color(0xFF472531),
    onPrimaryContainer = MaghribGoldSoft,
    secondary = MaghribEmerald,
    onSecondary = MaghribBackground,
    secondaryContainer = MaghribEmeraldContainer,
    onSecondaryContainer = Color(0xFFB4F4DE),
    tertiary = MaghribGoldSoft,
    onTertiary = MaghribBackground,
    background = MaghribBackground,
    onBackground = MaghribTextPrimary,
    surface = MaghribSurface,
    onSurface = MaghribTextPrimary,
    surfaceVariant = MaghribSurfaceVariant,
    onSurfaceVariant = MaghribTextSecondary,
    surfaceContainer = MaghribSurfaceContainer,
    outline = MaghribGlassBorder,
    outlineVariant = MaghribDivider,
    error = NightError,
    onError = MaghribBackground
)

private val NoorShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

fun resolveSkyMood(
    mode: NoorLightingMode,
    hour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
): NoorSkyMood {
    return when (mode) {
        NoorLightingMode.SACRED_NIGHT -> NoorSkyMood.SACRED_NIGHT
        NoorLightingMode.MORNING_LIGHT -> NoorSkyMood.MORNING_LIGHT
        NoorLightingMode.AUTO_TIME -> when (hour24) {
            in 4..6 -> NoorSkyMood.FAJR_DAWN
            in 7..14 -> NoorSkyMood.MORNING_LIGHT
            in 15..16 -> NoorSkyMood.ASR_AMBER
            in 17..19 -> NoorSkyMood.MAGHRIB_DUSK
            else -> NoorSkyMood.SACRED_NIGHT
        }
    }
}

fun resolveIsSacredNight(mode: NoorLightingMode): Boolean {
    return resolveSkyMood(mode).isDark
}

@Composable
fun NoorAlAbadTheme(
    lightingMode: NoorLightingMode = NoorLightingMode.SACRED_NIGHT,
    uiFontId: String = NoorUiFont.defaultFont.id,
    content: @Composable () -> Unit
) {
    val skyMood = resolveSkyMood(lightingMode)
    val colorScheme: ColorScheme = when (skyMood) {
        NoorSkyMood.FAJR_DAWN -> FajrDawnColorScheme
        NoorSkyMood.MORNING_LIGHT -> MorningLightColorScheme
        NoorSkyMood.ASR_AMBER -> AsrAmberColorScheme
        NoorSkyMood.MAGHRIB_DUSK -> MaghribDuskColorScheme
        NoorSkyMood.SACRED_NIGHT -> SacredNightColorScheme
    }

    val extendedColors = when (skyMood) {
        NoorSkyMood.FAJR_DAWN -> NoorExtendedColors(
            isSacredNight = true,
            skyMood = skyMood,
            skyTop = FajrBackground,
            skyHorizon = FajrSkyHorizon,
            goldPrimary = FajrGoldPrimary,
            goldSoft = FajrGoldSoft,
            emeraldAccent = FajrEmerald,
            emeraldSoftContainer = FajrEmeraldContainer,
            glassSurface = FajrGlassSurface,
            glassBorder = FajrGlassBorder,
            haloGlow = FajrHaloGlow,
            subtleDivider = FajrDivider,
            textPrimary = FajrTextPrimary,
            textSecondary = FajrTextSecondary
        )
        NoorSkyMood.MORNING_LIGHT -> NoorExtendedColors(
            isSacredNight = false,
            skyMood = skyMood,
            skyTop = DawnBackground,
            skyHorizon = DawnSkyHorizon,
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
        NoorSkyMood.ASR_AMBER -> NoorExtendedColors(
            isSacredNight = false,
            skyMood = skyMood,
            skyTop = AsrBackground,
            skyHorizon = AsrSkyHorizon,
            goldPrimary = AsrGoldPrimary,
            goldSoft = AsrGoldSoft,
            emeraldAccent = AsrEmerald,
            emeraldSoftContainer = AsrEmeraldContainer,
            glassSurface = AsrGlassSurface,
            glassBorder = AsrGlassBorder,
            haloGlow = AsrHaloGlow,
            subtleDivider = AsrDivider,
            textPrimary = AsrTextPrimary,
            textSecondary = AsrTextSecondary
        )
        NoorSkyMood.MAGHRIB_DUSK -> NoorExtendedColors(
            isSacredNight = true,
            skyMood = skyMood,
            skyTop = MaghribBackground,
            skyHorizon = MaghribSkyHorizon,
            goldPrimary = MaghribGoldPrimary,
            goldSoft = MaghribGoldSoft,
            emeraldAccent = MaghribEmerald,
            emeraldSoftContainer = MaghribEmeraldContainer,
            glassSurface = MaghribGlassSurface,
            glassBorder = MaghribGlassBorder,
            haloGlow = MaghribHaloGlow,
            subtleDivider = MaghribDivider,
            textPrimary = MaghribTextPrimary,
            textSecondary = MaghribTextSecondary
        )
        NoorSkyMood.SACRED_NIGHT -> NoorExtendedColors(
            isSacredNight = true,
            skyMood = skyMood,
            skyTop = NightBackground,
            skyHorizon = NightSkyHorizon,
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

    CompositionLocalProvider(
        LocalNoorColors provides extendedColors,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoorTypography(uiFontId),
            shapes = NoorShapes,
            content = content
        )
    }
}
