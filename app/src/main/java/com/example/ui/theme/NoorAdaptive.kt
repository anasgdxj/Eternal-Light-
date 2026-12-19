package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class NoorWindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class NoorAdaptiveMetrics(
    val widthClass: NoorWindowWidthClass,
    val horizontalPadding: Dp,
    val sectionSpacing: Dp,
    val contentMaxWidth: Dp,
    val gridColumns: Int,
    val useNavigationRail: Boolean
)

val LocalNoorAdaptive = staticCompositionLocalOf {
    NoorAdaptiveMetrics(
        widthClass = NoorWindowWidthClass.COMPACT,
        horizontalPadding = 16.dp,
        sectionSpacing = 14.dp,
        contentMaxWidth = 600.dp,
        gridColumns = 2,
        useNavigationRail = false
    )
}

/**
 * Container-driven adaptive layout provider using BoxWithConstraints so foldables,
 * tablets, split-screen windows, and phones adapt cleanly without hardcoded screen pixels.
 */
@Composable
fun ProvideNoorAdaptiveMetrics(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthClass = when {
            maxWidth >= 840.dp -> NoorWindowWidthClass.EXPANDED
            maxWidth >= 600.dp -> NoorWindowWidthClass.MEDIUM
            else -> NoorWindowWidthClass.COMPACT
        }
        val metrics = when (widthClass) {
            NoorWindowWidthClass.COMPACT -> NoorAdaptiveMetrics(
                widthClass = widthClass,
                horizontalPadding = 16.dp,
                sectionSpacing = 14.dp,
                contentMaxWidth = 580.dp,
                gridColumns = 2,
                useNavigationRail = false
            )
            NoorWindowWidthClass.MEDIUM -> NoorAdaptiveMetrics(
                widthClass = widthClass,
                horizontalPadding = 24.dp,
                sectionSpacing = 16.dp,
                contentMaxWidth = 680.dp,
                gridColumns = 2,
                useNavigationRail = false
            )
            NoorWindowWidthClass.EXPANDED -> NoorAdaptiveMetrics(
                widthClass = widthClass,
                horizontalPadding = 32.dp,
                sectionSpacing = 18.dp,
                contentMaxWidth = 980.dp,
                gridColumns = 3,
                useNavigationRail = true
            )
        }
        CompositionLocalProvider(LocalNoorAdaptive provides metrics) {
            content()
        }
    }
}
