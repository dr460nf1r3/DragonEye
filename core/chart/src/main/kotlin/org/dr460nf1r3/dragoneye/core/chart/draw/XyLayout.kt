package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.XyChart

// A finger is not exact, and a small point is far smaller than it.
private val TOUCH_DISTANCE = 24.dp

/** Everything about an XY chart that depends on its size and on the visible part of its axis. */
internal class XyLayout(
    val axes: PlotLayout,
    val series: List<XyMarks>,
    /** The visible points, by their place in the order of the chart. */
    val marks: Map<Long, XyMark>,
    private val reach: Float,
) {
    val area: Rect get() = axes.frame.area

    fun pointAt(position: Offset): Long? = marks.nearestTo(position, reach)
}

/** The point nearest to a finger, or null if it touches none. A large point is touched on its whole area. */
internal fun Map<Long, XyMark>.nearestTo(
    position: Offset,
    reach: Float,
): Long? =
    mapValues { (_, mark) -> (mark.center - position).getDistance() to mark.radius }
        .filterValues { (distance, radius) -> distance <= maxOf(a = reach, b = radius) }
        .minByOrNull { (_, measured) -> measured.first }
        ?.key

internal fun xyLayout(
    chart: XyChart,
    window: LongRange,
    size: Size,
    text: PlotText,
): XyLayout {
    val lines = chart.series.map { it.line }
    val axes = lines.groupBy { it.axis }.map { (key, members) -> ChartAxis(key, members) }
    val layout =
        axesLayout(
            model = TimeSeriesModel(series = lines, axes = axes, window = window),
            size = size,
            labels = chart.axis.labels,
            text = text,
        )
    val places = chart.series.map { points -> PointPlaces(points, layout, text) }
    return XyLayout(
        axes = layout,
        series = places.map { it.marks() },
        marks =
            chart.pointsIn(window).associateWith { index ->
                chart.ordered[index.toInt()].let { (series, point) -> places[series].markOf(point) }
            },
        reach = text.pixels(TOUCH_DISTANCE),
    )
}
