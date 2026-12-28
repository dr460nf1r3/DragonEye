package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Style

/** A connection between two elements. The [color] of the text stands for null. */
internal data class DrawnLine(
    val points: List<Offset>,
    val width: Float,
    val color: MarkColor?,
    val arrow: Arrow,
    val style: Style,
)
