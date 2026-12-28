package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle

private const val DEFAULT_OPACITY = 50
private const val DEFAULT_LINE_WIDTH = 2

internal data class XyStyle(
    val hasPoints: Boolean,
    val isSquare: Boolean,
    val outlineWidth: Double,
    val fillOpacity: Int,
    /** Zero without a line. */
    val lineWidth: Int,
    val line: PointStyle.Line,
)

/** Ported from prepSeries in public/app/plugins/panel/xychart/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun FieldOptions.toXyStyle(): XyStyle {
    val marks = points?.marks ?: PointStyle.Marks.POINTS
    return XyStyle(
        hasPoints = marks != PointStyle.Marks.LINES,
        isSquare = points?.shape == PointStyle.Shape.SQUARE,
        outlineWidth = points?.outlineWidth ?: 1.0,
        fillOpacity = graph?.fillOpacity ?: DEFAULT_OPACITY,
        lineWidth = if (marks == PointStyle.Marks.POINTS) 0 else graph?.lineWidth ?: DEFAULT_LINE_WIDTH,
        line = points?.line ?: PointStyle.Line(emptyList()),
    )
}
