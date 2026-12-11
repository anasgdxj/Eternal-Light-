package com.example.ui.components

import androidx.annotation.StringRes
import com.example.R
import com.example.domain.model.AthkarOverlayStyle
import com.example.domain.model.OverlayPosition
import com.example.domain.model.OverlayShapeType

@StringRes
fun AthkarOverlayStyle.localizedNameRes(): Int = when (id) {
    1 -> R.string.style_01
    2 -> R.string.style_02
    3 -> R.string.style_03
    4 -> R.string.style_04
    5 -> R.string.style_05
    6 -> R.string.style_06
    7 -> R.string.style_07
    8 -> R.string.style_08
    9 -> R.string.style_09
    10 -> R.string.style_10
    11 -> R.string.style_11
    12 -> R.string.style_12
    13 -> R.string.style_13
    14 -> R.string.style_14
    15 -> R.string.style_15
    16 -> R.string.style_16
    17 -> R.string.style_17
    18 -> R.string.style_18
    19 -> R.string.style_19
    20 -> R.string.style_20
    21 -> R.string.style_21
    22 -> R.string.style_22
    23 -> R.string.style_23
    24 -> R.string.style_24
    25 -> R.string.style_25
    26 -> R.string.style_26
    27 -> R.string.style_27
    28 -> R.string.style_28
    29 -> R.string.style_29
    30 -> R.string.style_30
    else -> R.string.floating_selected_style
}

@StringRes
fun OverlayPosition.localizedLabelRes(): Int = when (this) {
    OverlayPosition.TOP_CENTER -> R.string.overlay_position_top
    OverlayPosition.SIDE_EDGE -> R.string.overlay_position_side
    OverlayPosition.BOTTOM_SMART -> R.string.overlay_position_bottom
}

@StringRes
fun OverlayShapeType.localizedLabelRes(): Int = when (this) {
    OverlayShapeType.CAPSULE -> R.string.overlay_shape_capsule
    OverlayShapeType.DYNAMIC_ISLAND -> R.string.overlay_shape_dynamic_island
    OverlayShapeType.SIDE_TAB -> R.string.overlay_shape_side_tab
    OverlayShapeType.MAGNETIC_BUBBLE -> R.string.overlay_shape_magnetic_bubble
    OverlayShapeType.FRAMELESS_TEXT -> R.string.overlay_shape_frameless_text
}
