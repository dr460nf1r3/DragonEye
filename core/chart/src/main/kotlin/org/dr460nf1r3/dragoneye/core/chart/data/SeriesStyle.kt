package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Drawing
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Gaps
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Interpolation
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Points
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Transform

/** How one series is drawn, with the values of Grafana for the options that the dashboard does not set. */
internal data class SeriesStyle(
    val drawing: Drawing = Drawing.LINE,
    val interpolation: Interpolation = Interpolation.LINEAR,
    val lineWidth: Int = 1,
    val fillOpacity: Int = 0,
    val points: Points = Points.AUTO,
    val gaps: Gaps = Gaps.Open,
)

internal fun GraphStyle?.toSeriesStyle(): SeriesStyle {
    val standard = SeriesStyle()
    val isConstant = this?.transform == Transform.CONSTANT
    return SeriesStyle(
        drawing = this?.drawing.takeIf { !isConstant } ?: standard.drawing,
        interpolation = this?.interpolation ?: standard.interpolation,
        lineWidth = this?.lineWidth ?: standard.lineWidth,
        fillOpacity = this?.fillOpacity ?: standard.fillOpacity,
        points = if (isConstant) Points.NEVER else this?.points ?: standard.points,
        gaps = this?.gaps ?: standard.gaps,
    )
}
