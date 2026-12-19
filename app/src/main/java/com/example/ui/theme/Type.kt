package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

enum class NoorUiFont(
    val id: String,
    val labelArabic: String,
    val descriptionArabic: String
) {
    CAIRO("cairo", "كايرو", "واضح ومتوازن للاستخدام اليومي"),
    TAJAWAL("tajawal", "تجوال", "حديث وخفيف للعناوين والقراءة"),
    ALMARAI("almarai", "المراعي", "حروف عربية مريحة وواضحة"),
    IBM_PLEX("ibm_plex", "IBM Plex Sans Arabic", "هندسي ومنظم للواجهات"),
    NOTO_NASKH("noto_naskh", "نسخ", "طابع عربي تقليدي للنصوص");

    companion object {
        val defaultFont: NoorUiFont = CAIRO

        fun fromId(id: String?): NoorUiFont =
            entries.firstOrNull { it.id == id } ?: defaultFont
    }
}

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri, FontWeight.Bold)
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold)
)

val NotoNaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold)
)

val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai, FontWeight.Normal),
    Font(R.font.almarai, FontWeight.Medium),
    Font(R.font.almarai, FontWeight.SemiBold),
    Font(R.font.almarai, FontWeight.Bold)
)

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)

fun resolveNoorUiFontFamily(fontId: String): FontFamily {
    return when (NoorUiFont.fromId(fontId)) {
        NoorUiFont.CAIRO -> CairoFontFamily
        NoorUiFont.TAJAWAL -> TajawalFontFamily
        NoorUiFont.ALMARAI -> AlmaraiFontFamily
        NoorUiFont.IBM_PLEX -> IbmPlexArabicFontFamily
        NoorUiFont.NOTO_NASKH -> NotoNaskhFontFamily
    }
}

fun TextStyle.tabularNumerals(): TextStyle = copy(fontFeatureSettings = "tnum")

fun NoorTypography(
    uiFontId: String = NoorUiFont.IBM_PLEX.id,
    textScale: Float = 1.0f
): Typography {
    val uiFontFamily = resolveNoorUiFontFamily(uiFontId)
    val s = textScale.coerceIn(0.90f, 1.20f)

    return Typography(
        displayLarge = TextStyle(
            fontFamily = AmiriFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (38f * s).sp,
            lineHeight = (52f * s).sp
        ),
        displayMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (31f * s).sp,
            lineHeight = (40f * s).sp,
            letterSpacing = (-0.3).sp
        ),
        displaySmall = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (27f * s).sp,
            lineHeight = (35f * s).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (24f * s).sp,
            lineHeight = (33f * s).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (20f * s).sp,
            lineHeight = (28f * s).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (18f * s).sp,
            lineHeight = (26f * s).sp
        ),
        titleLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (17f * s).sp,
            lineHeight = (24f * s).sp
        ),
        titleMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15.5f * s).sp,
            lineHeight = (22f * s).sp
        ),
        titleSmall = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (15.5f * s).sp,
            lineHeight = (24f * s).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14f * s).sp,
            lineHeight = (21f * s).sp
        ),
        bodySmall = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (12.5f * s).sp,
            lineHeight = (18f * s).sp
        ),
        labelLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (13.5f * s).sp,
            lineHeight = (18f * s).sp
        ),
        labelMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp
        ),
        labelSmall = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11f * s).sp,
            lineHeight = (15f * s).sp
        )
    )
}

fun quranVerseTextStyle(fontSizeSp: Float): TextStyle = TextStyle(
    fontFamily = AmiriFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.85f).sp
)
