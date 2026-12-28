package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.Brush

/** A part of the arc from the share [start] to the share [end]. */
internal data class GaugePart(
    val start: Float,
    val end: Float,
    val brush: Brush,
)
