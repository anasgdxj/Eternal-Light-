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
    Font(R.font.tajawal_downloadable, FontWeight.Normal),
    Font(R.font.tajawal_bold_downloadable, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Bold)
)

val AlmaraiFontFamily = FontFamily(
    Font(R.font.almarai_downloadable, FontWeight.Normal),
    Font(R.font.almarai_bold_downloadable, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Bold)
)

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_downloadable, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_bold_downloadable, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Bold)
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

fun NoorTypography(uiFontId: String = NoorUiFont.defaultFont.id): Typography {
    val uiFontFamily = resolveNoorUiFontFamily(uiFontId)

    return Typography(
        displayLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            lineHeight = 54.sp
        ),
        displayMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 44.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 38.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 32.sp
        ),
        titleLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 28.sp
        ),
        titleMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 28.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 22.sp
        ),
        labelLarge = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = uiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    )
}

fun quranVerseTextStyle(fontSizeSp: Float): TextStyle = TextStyle(
    fontFamily = AmiriFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.85f).sp
)
