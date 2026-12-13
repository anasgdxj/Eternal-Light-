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
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.stringsFor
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
    onPrimary = Color(0xFF14110B),
    primaryContainer = Color(0xFF282117),
    onPrimaryContainer = NightGoldSoft,
    secondary = NightEmerald,
    onSecondary = NightBackground,
    secondaryContainer = NightEmeraldContainer,
    onSecondaryContainer = NightGoldSoft,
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
    primaryContainer = Color(0xFFF3ECE0),
    onPrimaryContainer = Color(0xFF3E2D08),
    secondary = DawnEmerald,
    onSecondary = Color.White,
    secondaryContainer = DawnEmeraldContainer,
    onSecondaryContainer = Color(0xFF3E2D08),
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
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

fun resolveSkyMood(
    mode: NoorLightingMode,
    hour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
): NoorSkyMood {
    return when (mode) {
        NoorLightingMode.SACRED_NIGHT -> NoorSkyMood.SACRED_NIGHT
        NoorLightingMode.MORNING_LIGHT -> NoorSkyMood.MORNING_LIGHT
        NoorLightingMode.AUTO_TIME -> when (hour24) {
            in 4..5 -> NoorSkyMood.FAJR_DAWN
            in 6..14 -> NoorSkyMood.MORNING_LIGHT
            in 15..16 -> NoorSkyMood.ASR_AMBER
            in 17..18 -> NoorSkyMood.MAGHRIB_DUSK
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
    uiFontId: String = NoorUiFont.IBM_PLEX.id,
    uiTextScale: Float = 1.0f,
    appLanguage: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val skyMood = resolveSkyMood(lightingMode)
    val isDark = skyMood.isDark
    val colorScheme: ColorScheme = if (isDark) SacredNightColorScheme else MorningLightColorScheme

    val extendedColors = if (isDark) {
        NoorExtendedColors(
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
    } else {
        NoorExtendedColors(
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
    }

    val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val appStrings = stringsFor(appLanguage)

    CompositionLocalProvider(
        LocalNoorColors provides extendedColors,
        LocalAppStrings provides appStrings,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoorTypography(uiFontId = uiFontId, textScale = uiTextScale),
            shapes = NoorShapes,
            content = content
        )
    }
}
