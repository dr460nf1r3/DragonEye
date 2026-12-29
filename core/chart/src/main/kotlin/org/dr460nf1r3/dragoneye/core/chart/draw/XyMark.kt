package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor

/** Where one point of an XY chart is on the screen. */
internal data class XyMark(
    val center: Offset,
    val radius: Float,
    val color: ChartColor,
)
