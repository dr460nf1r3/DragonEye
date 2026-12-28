package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.Dp

/** The [around] that fits, the largest [step] of the value next to it, and the height that is left for the value. */
internal data class Arrangement(
    val around: Surroundings,
    val step: WidgetText,
    val height: Dp,
)
