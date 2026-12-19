package com.example.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Unified Design System Tokens for Noor Al-Abad (Android Compose).
 * Synchronized with `/design-system/tokens.json` and `/design-system/noor-tokens.css`.
 */
object NoorDesignTokens {

    object Spacing {
        val Xs: Dp = 4.dp
        val Sm: Dp = 8.dp
        val Md: Dp = 12.dp
        val Lg: Dp = 16.dp
        val Xl: Dp = 20.dp
        val Xxl: Dp = 24.dp
        val SectionGap: Dp = 14.dp
        val CardGap: Dp = 10.dp
    }

    object Radii {
        val Xs: Dp = 8.dp
        val Sm: Dp = 12.dp
        val Md: Dp = 16.dp
        val Lg: Dp = 20.dp
        val Xl: Dp = 24.dp
        val HeroCard: Dp = 22.dp
        val QuietCard: Dp = 16.dp
        val RealmTile: Dp = 16.dp
        val IconBadge: Dp = 11.dp
        val Pill: Dp = 999.dp
    }

    object Elevation {
        val None: Dp = 0.dp
        val QuietLight: Dp = 1.dp
        val Floating: Dp = 6.dp
        val HeroGlass: Dp = 8.dp
    }

    object Stroke {
        val Hairline: Dp = 0.65.dp
        val Standard: Dp = 1.dp
        val Highlight: Dp = 1.25.dp
    }

    object Glass {
        val RestBlurRadius: Dp = 18.dp
        val HoverBlurRadius: Dp = 28.dp
    }

    object Motion {
        const val FastMs: Int = 180
        const val MediumMs: Int = 280
        const val SlowMs: Int = 420
    }
}
