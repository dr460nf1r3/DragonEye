package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.ui.graphics.Color

/** The steps of one hue from dark to light that Material Color Utilities calculated. The name is the lightness. */
internal data class Tones(
    val t10: Color,
    val t20: Color,
    val t30: Color,
    val t40: Color,
    val t80: Color,
    val t90: Color,
    val t95: Color,
    val t98: Color,
)
