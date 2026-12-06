package com.example.domain.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

enum class ShareCardThemeStyle(
    val labelArabic: String,
    val bgTop: Int,
    val bgBottom: Int,
    val accentGold: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val glowAlpha: Int
) {
    SACRED_NIGHT(
        labelArabic = "الليل القدسي",
        bgTop = 0xFF0A1424.toInt(),
        bgBottom = 0xFF040811.toInt(),
        accentGold = 0xFFD4AF37.toInt(),
        textPrimary = 0xFFF8F4EC.toInt(),
        textSecondary = 0xFFB8C7D9.toInt(),
        glowAlpha = 55
    ),
    MORNING_LIGHT(
        labelArabic = "النور الصباحي",
        bgTop = 0xFFFAF6EE.toInt(),
        bgBottom = 0xFFEFE6D5.toInt(),
        accentGold = 0xFFB3841A.toInt(),
        textPrimary = 0xFF1A222D.toInt(),
        textSecondary = 0xFF4D5968.toInt(),
        glowAlpha = 45
    ),
    EMERALD_SANCTUARY(
        labelArabic = "الزمرد الهادئ",
        bgTop = 0xFF0D231F.toInt(),
        bgBottom = 0xFF071412.toInt(),
        accentGold = 0xFFE6C567.toInt(),
        textPrimary = 0xFFF2FAF7.toInt(),
        textSecondary = 0xFFA4CBC2.toInt(),
        glowAlpha = 60
    )
}

data class ShareCardPayload(
    val categoryLabel: String,
    val mainTextArabic: String,
    val attributionArabic: String,
    val reflectionHint: String? = null
)

object ShareCardBitmapRenderer {

    fun renderCardBitmap(
        context: Context,
        payload: ShareCardPayload,
        style: ShareCardThemeStyle
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val amiriTypeface = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull()
            ?: Typeface.SERIF
        val cairoTypeface = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull()
            ?: Typeface.SANS_SERIF

        // 1. Background Linear Gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                style.bgTop, style.bgBottom, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Central Radial Sanctuary Halo
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f, height * 0.42f, 520f,
                intArrayOf((style.glowAlpha shl 24) or (style.accentGold and 0x00FFFFFF), 0x00000000),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width * 0.5f, height * 0.42f, 520f, haloPaint)

        // 3. Sacred Double Ornamental Frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 3f
            color = (0x88 shl 24) or (style.accentGold and 0x00FFFFFF)
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 44f, 44f, framePaint)

        framePaint.strokeWidth = 1.5f
        framePaint.color = (0x45 shl 24) or (style.accentGold and 0x00FFFFFF)
        canvas.drawRoundRect(RectF(72f, 72f, width - 72f, height - 72f), 32f, 32f, framePaint)

        // Subtle 8-pointed decorative seal at top center
        val sealCx = width * 0.5f
        val sealCy = 152f
        val sealR = 26f
        val sealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = style.accentGold
        }
        canvas.save()
        canvas.drawRect(sealCx - sealR, sealCy - sealR, sealCx + sealR, sealCy + sealR, sealPaint)
        canvas.rotate(45f, sealCx, sealCy)
        canvas.drawRect(sealCx - sealR, sealCy - sealR, sealCx + sealR, sealCy + sealR, sealPaint)
        canvas.restore()

        // 4. Category Badge Text
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentGold
            textSize = 36f
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(payload.categoryLabel, width * 0.5f, 236f, badgePaint)

        // 5. Main Arabic Text (StaticLayout centered)
        val contentWidth = width - 200
        val mainTextSize = when {
            payload.mainTextArabic.length > 210 -> 44f
            payload.mainTextArabic.length > 110 -> 52f
            else -> 62f
        }
        val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.textPrimary
            textSize = mainTextSize
            typeface = amiriTypeface
        }
        val mainLayout = StaticLayout.Builder.obtain(
            payload.mainTextArabic, 0, payload.mainTextArabic.length, mainPaint, contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.18f)
            .build()

        val mainStartY = ((height * 0.46f) - (mainLayout.height / 2f)).coerceAtLeast(280f)
        canvas.save()
        canvas.translate(100f, mainStartY)
        mainLayout.draw(canvas)
        canvas.restore()

        // 6. Optional Reflection Hint + Source Attribution
        val attrY = (mainStartY + mainLayout.height + 56f).coerceAtMost(height - 250f)
        if (!payload.reflectionHint.isNullOrBlank()) {
            val hintPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = style.textSecondary
                textSize = 32f
                typeface = cairoTypeface
            }
            val hintLayout = StaticLayout.Builder.obtain(
                payload.reflectionHint, 0, payload.reflectionHint.length, hintPaint, contentWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(3)
                .build()
            canvas.save()
            canvas.translate(100f, attrY)
            hintLayout.draw(canvas)
            canvas.restore()
        }

        val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentGold
            textSize = 32f
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
        }
        val sourceLayout = StaticLayout.Builder.obtain(
            payload.attributionArabic, 0, payload.attributionArabic.length, sourcePaint, contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(100f, (height - 210f).coerceAtLeast(attrY + 72f))
        sourceLayout.draw(canvas)
        canvas.restore()

        // 7. Brand Footer Watermark
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (0xBB shl 24) or (style.textSecondary and 0x00FFFFFF)
            textSize = 28f
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("نُور الأَبَد • واحة السكينة والتدبر", width * 0.5f, height - 90f, footerPaint)

        return bitmap
    }

    fun shareCardImage(
        context: Context,
        payload: ShareCardPayload,
        style: ShareCardThemeStyle
    ) {
        val bitmap = renderCardBitmap(context, payload, style)
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "noor_card_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${payload.mainTextArabic}\n— ${payload.attributionArabic}\nعبر تطبيق نُور الأَبَد"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "مشاركة البطاقة النورانية").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
