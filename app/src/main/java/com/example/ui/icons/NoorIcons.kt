package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom duotone-compatible Islamic geometric vector icon pack for Noor Al-Abad.
 * Paths combine 1.0f strokes with 0.18f-0.24f soft fills so Material Compose [Icon] tinting
 * automatically creates cohesive luminous depth across Night, Morning, and Sepia themes.
 */
object NoorIcons {

    val PortalMihrab: ImageVector by lazy {
        noorVector("NoorPortalMihrab") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.18f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 20.5f)
                verticalLineTo(12f)
                curveTo(5f, 8.2f, 7.8f, 5.2f, 12f, 3.2f)
                curveTo(16.2f, 5.2f, 19f, 8.2f, 19f, 12f)
                verticalLineTo(20.5f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.92f
            ) {
                moveTo(12f, 8.6f)
                lineTo(13.15f, 11.45f)
                lineTo(16f, 12.6f)
                lineTo(13.15f, 13.75f)
                lineTo(12f, 16.6f)
                lineTo(10.85f, 13.75f)
                lineTo(8f, 12.6f)
                lineTo(10.85f, 11.45f)
                close()
            }
        }
    }

    val MushafOpen: ImageVector by lazy {
        noorVector("NoorMushafOpen") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.18f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.2f, 6.4f)
                curveTo(6.2f, 5.4f, 9.4f, 5.8f, 12f, 7.6f)
                curveTo(14.6f, 5.8f, 17.8f, 5.4f, 20.8f, 6.4f)
                verticalLineTo(18.6f)
                curveTo(17.8f, 17.5f, 14.6f, 17.9f, 12f, 19.6f)
                curveTo(9.4f, 17.9f, 6.2f, 17.5f, 3.2f, 18.6f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.55f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 7.8f)
                verticalLineTo(19.4f)
                moveTo(6.2f, 10.2f)
                curveTo(7.7f, 9.9f, 9f, 10.1f, 9.9f, 10.6f)
                moveTo(6.2f, 13.4f)
                curveTo(7.7f, 13.1f, 9f, 13.3f, 9.9f, 13.8f)
                moveTo(14.1f, 10.6f)
                curveTo(15f, 10.1f, 16.3f, 9.9f, 17.8f, 10.2f)
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.9f
            ) {
                moveTo(15.2f, 6.1f)
                horizontalLineTo(17.6f)
                verticalLineTo(12.2f)
                lineTo(16.4f, 10.9f)
                lineTo(15.2f, 12.2f)
                close()
            }
        }
    }

    val QiblaCompass: ImageVector by lazy {
        noorVector("NoorQiblaCompass") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.14f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f
            ) {
                moveTo(12f, 2.8f)
                lineTo(18.5f, 5.5f)
                lineTo(21.2f, 12f)
                lineTo(18.5f, 18.5f)
                lineTo(12f, 21.2f)
                lineTo(5.5f, 18.5f)
                lineTo(2.8f, 12f)
                lineTo(5.5f, 5.5f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.9f
            ) {
                moveTo(14.8f, 7.6f)
                lineTo(13.2f, 13.6f)
                lineTo(9.2f, 16.4f)
                lineTo(10.8f, 10.4f)
                close()
            }
        }
    }

    val TasbihRosary: ImageVector by lazy {
        noorVector("NoorTasbihRosary") {
            path(
                stroke = SolidColor(Color.White),
                strokeAlpha = 0.5f,
                strokeLineWidth = 1.4f
            ) {
                moveTo(12f, 4.5f)
                arcTo(7.5f, 7.5f, 0f, true, false, 12f, 19.5f)
                arcTo(7.5f, 7.5f, 0f, true, false, 12f, 4.5f)
            }
            val beadCenters = listOf(
                12f to 4.2f,
                17.5f to 6.5f,
                19.8f to 12f,
                17.5f to 17.5f,
                12f to 19.8f,
                6.5f to 17.5f,
                4.2f to 12f,
                6.5f to 6.5f
            )
            beadCenters.forEach { (cx, cy) ->
                path(
                    fill = SolidColor(Color.White),
                    fillAlpha = 0.92f
                ) {
                    moveTo(cx, cy - 1.55f)
                    arcTo(1.55f, 1.55f, 0f, true, false, cx, cy + 1.55f)
                    arcTo(1.55f, 1.55f, 0f, true, false, cx, cy - 1.55f)
                }
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.25f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.5f
            ) {
                moveTo(12f, 9.6f)
                arcTo(2.4f, 2.4f, 0f, true, false, 12f, 14.4f)
                arcTo(2.4f, 2.4f, 0f, true, false, 12f, 9.6f)
            }
        }
    }

    val AdhkarSunrise: ImageVector by lazy {
        noorVector("NoorAdhkarSunrise") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.22f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(7f, 15.5f)
                arcTo(5f, 5f, 0f, false, true, 17f, 15.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3.5f, 18.2f)
                horizontalLineTo(20.5f)
                moveTo(7.2f, 20.8f)
                horizontalLineTo(16.8f)
                moveTo(12f, 4.2f)
                verticalLineTo(7.1f)
                moveTo(6.1f, 6.8f)
                lineTo(8.1f, 8.8f)
                moveTo(17.9f, 6.8f)
                lineTo(15.9f, 8.8f)
            }
        }
    }

    val FloatingIsle: ImageVector by lazy {
        noorVector("NoorFloatingIsle") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.22f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 9.2f)
                curveTo(4.2f, 7.1f, 5.9f, 5.4f, 8f, 5.4f)
                horizontalLineTo(16f)
                curveTo(18.1f, 5.4f, 19.8f, 7.1f, 19.8f, 9.2f)
                curveTo(19.8f, 11.3f, 18.1f, 13f, 16f, 13f)
                horizontalLineTo(8f)
                curveTo(5.9f, 13f, 4.2f, 11.3f, 4.2f, 9.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.65f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6.5f, 16.5f)
                horizontalLineTo(17.5f)
                moveTo(9.2f, 19.6f)
                horizontalLineTo(14.8f)
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.9f
            ) {
                moveTo(9f, 8f)
                arcTo(1.2f, 1.2f, 0f, true, false, 9f, 10.4f)
                arcTo(1.2f, 1.2f, 0f, true, false, 9f, 8f)
            }
        }
    }

    val LunarCrescent: ImageVector by lazy {
        noorVector("NoorLunarCrescent") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.22f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.2f, 3.8f)
                arcTo(8.5f, 8.5f, 0f, true, false, 20.2f, 16.9f)
                arcTo(6.8f, 6.8f, 0f, true, true, 14.2f, 3.8f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.92f
            ) {
                moveTo(17.6f, 6.2f)
                lineTo(18.4f, 8.3f)
                lineTo(20.5f, 9.1f)
                lineTo(18.4f, 9.9f)
                lineTo(17.6f, 12f)
                lineTo(16.8f, 9.9f)
                lineTo(14.7f, 9.1f)
                lineTo(16.8f, 8.3f)
                close()
            }
        }
    }

    val AsmaStar: ImageVector by lazy {
        noorVector("NoorAsmaStar") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.18f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                lineTo(14.6f, 6f)
                lineTo(18.6f, 5.4f)
                lineTo(18f, 9.4f)
                lineTo(21.2f, 12f)
                lineTo(18f, 14.6f)
                lineTo(18.6f, 18.6f)
                lineTo(14.6f, 18f)
                lineTo(12f, 21.2f)
                lineTo(9.4f, 18f)
                lineTo(5.4f, 18.6f)
                lineTo(6f, 14.6f)
                lineTo(2.8f, 12f)
                lineTo(6f, 9.4f)
                lineTo(5.4f, 5.4f)
                lineTo(9.4f, 6f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.9f
            ) {
                moveTo(12f, 9.8f)
                arcTo(2.2f, 2.2f, 0f, true, false, 12f, 14.2f)
                arcTo(2.2f, 2.2f, 0f, true, false, 12f, 9.8f)
            }
        }
    }

    val KhatmahOrbit: ImageVector by lazy {
        noorVector("NoorKhatmahOrbit") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.15f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3.2f)
                arcTo(8.8f, 8.8f, 0f, true, true, 3.9f, 15.5f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeAlpha = 0.48f,
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3.2f, 12f)
                arcTo(8.8f, 8.8f, 0f, false, true, 9.1f, 3.7f)
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.8f, 12.2f)
                lineTo(11.1f, 14.5f)
                lineTo(15.6f, 9.8f)
            }
        }
    }

    val MihrabSanctuary: ImageVector by lazy {
        noorVector("NoorMihrabSanctuary") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.2f, 20.5f)
                verticalLineTo(10.8f)
                curveTo(5.2f, 7.3f, 8.2f, 4.4f, 12f, 3f)
                curveTo(15.8f, 4.4f, 18.8f, 7.3f, 18.8f, 10.8f)
                verticalLineTo(20.5f)
                moveTo(12f, 3.5f)
                verticalLineTo(8.2f)
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.24f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.4f, 10.2f)
                lineTo(12f, 8.2f)
                lineTo(14.6f, 10.2f)
                lineTo(13.8f, 15.6f)
                horizontalLineTo(10.2f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.9f
            ) {
                moveTo(12f, 17f)
                lineTo(13f, 18.6f)
                lineTo(12f, 20.2f)
                lineTo(11f, 18.6f)
                close()
            }
        }
    }

    val KnowledgeLantern: ImageVector by lazy {
        noorVector("NoorKnowledgeLantern") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.20f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                verticalLineTo(5.5f)
                moveTo(8.5f, 7.8f)
                lineTo(12f, 5.5f)
                lineTo(15.5f, 7.8f)
                lineTo(16.6f, 15.8f)
                lineTo(12f, 18.4f)
                lineTo(7.4f, 15.8f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 9.6f)
                verticalLineTo(13.6f)
                moveTo(10f, 11.6f)
                horizontalLineTo(14f)
                moveTo(8f, 20.8f)
                horizontalLineTo(16f)
            }
        }
    }

    val JournalQuill: ImageVector by lazy {
        noorVector("NoorJournalQuill") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.16f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 4.2f)
                horizontalLineTo(15.5f)
                curveTo(16.9f, 4.2f, 18f, 5.3f, 18f, 6.7f)
                verticalLineTo(18.5f)
                curveTo(18f, 19.9f, 16.9f, 21f, 15.5f, 21f)
                horizontalLineTo(5.5f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.9f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.6f, 4.4f)
                lineTo(13.2f, 11.8f)
                lineTo(11.4f, 15.2f)
                lineTo(14.8f, 13.4f)
                lineTo(22f, 6.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.55f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(8.2f, 9.5f)
                horizontalLineTo(12.2f)
                moveTo(8.2f, 17.5f)
                horizontalLineTo(14.5f)
            }
        }
    }

    val IslamicRosetteSettings: ImageVector by lazy {
        noorVector("NoorIslamicRosetteSettings") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.16f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                lineTo(14.2f, 5.4f)
                lineTo(17.6f, 4.8f)
                lineTo(18.4f, 8.2f)
                lineTo(21.2f, 10.2f)
                lineTo(19.6f, 13.4f)
                lineTo(20.8f, 16.6f)
                lineTo(17.6f, 18f)
                lineTo(16.2f, 21.1f)
                lineTo(12.9f, 20.1f)
                lineTo(10.1f, 21.4f)
                lineTo(8f, 18.6f)
                lineTo(4.6f, 18.6f)
                lineTo(4.8f, 15.2f)
                lineTo(2.4f, 12.6f)
                lineTo(4.4f, 9.7f)
                lineTo(3.8f, 6.3f)
                lineTo(7.2f, 5.8f)
                lineTo(9.1f, 3.1f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.15f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f
            ) {
                moveTo(12f, 8.6f)
                arcTo(3.4f, 3.4f, 0f, true, false, 12f, 15.4f)
                arcTo(3.4f, 3.4f, 0f, true, false, 12f, 8.6f)
            }
        }
    }

    val BlurShield: ImageVector by lazy {
        noorVector("NoorBlurShield") {
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.20f,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.8f)
                lineTo(19.2f, 5.8f)
                verticalLineTo(11.4f)
                curveTo(19.2f, 16.1f, 16.1f, 19.7f, 12f, 21.2f)
                curveTo(7.9f, 19.7f, 4.8f, 16.1f, 4.8f, 11.4f)
                verticalLineTo(5.8f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
                fillAlpha = 0.85f
            ) {
                moveTo(12f, 8.8f)
                curveTo(9.4f, 8.8f, 7.6f, 10.7f, 7.2f, 11.8f)
                curveTo(7.6f, 12.9f, 9.4f, 14.8f, 12f, 14.8f)
                curveTo(14.6f, 14.8f, 16.4f, 12.9f, 16.8f, 11.8f)
                curveTo(16.4f, 10.7f, 14.6f, 8.8f, 12f, 8.8f)
                close()
            }
        }
    }
}

private inline fun noorVector(
    name: String,
    block: ImageVector.Builder.() -> Unit
): ImageVector {
    return ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()
}
