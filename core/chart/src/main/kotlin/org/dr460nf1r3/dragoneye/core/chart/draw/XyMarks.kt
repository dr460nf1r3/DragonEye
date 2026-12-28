package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.XyStyle

internal data class XyMarks(
    val style: XyStyle,
    val color: ChartColor,
    /** Those near the visible part of the axis. */
    val points: List<XyMark>,
    val line: Path,
    val stroke: Stroke,
    val outline: Stroke,
)
