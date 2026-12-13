package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.glass.GlassStyle

/**
 * Shared material recipes for Noor's Liquid Glass surfaces.
 *
 * Large, text-heavy panels use a softer tint and lower highlight response.
 * Compact controls use a lighter tint to keep the surrounding atmosphere visible.
 */
@OptIn(ExperimentalHazeApi::class)
internal object NoorGlassMaterials {
    fun card(isNight: Boolean, shape: RoundedCornerShape): GlassStyle =
        GlassStyle {
            tint(
                if (isNight) {
                    Color(0xFF172027).copy(alpha = 0.26f)
                } else {
                    Color.White.copy(alpha = 0.30f)
                }
            )
            specularIntensity(0.32f)
            ambientResponse(0.28f)
            edgeSoftness(16.dp)
            shape(shape)
        }

    fun control(isNight: Boolean, shape: RoundedCornerShape): GlassStyle =
        GlassStyle {
            tint(
                if (isNight) {
                    Color(0xFF172027).copy(alpha = 0.22f)
                } else {
                    Color.White.copy(alpha = 0.24f)
                }
            )
            specularIntensity(0.30f)
            ambientResponse(0.22f)
            edgeSoftness(12.dp)
            shape(shape)
        }
}
