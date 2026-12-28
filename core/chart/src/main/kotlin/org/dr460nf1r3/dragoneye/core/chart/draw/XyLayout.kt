package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartAxis
import org.dr460nf1r3.dragoneye.core.chart.data.TimeSeriesModel
import org.dr460nf1r3.dragoneye.core.chart.data.XyChart

// A finger is not exact, and a small point is far smaller than it.
private val TOUCH_DISTANCE = 24.dp
private val RING_WIDTH = 2.dp

/** Everything about an XY chart that depends on its size and on the visible part of its axis. */
internal class XyLayout(
    val axes: PlotLayout,
    val series: List<XyMarks>,
    val visible: VisibleMarks,
    val ring: Stroke,
    private val reach: Float,
) {
    val area: Rect get() = axes.frame.area

    fun pointAt(position: Offset): Long? = visible.nearestTo(position, reach)
}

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
    val visible = chart.pointsIn(window)
    return XyLayout(
        axes = layout,
        series = places.map { it.marks() },
        visible =
            VisibleMarks(
                first = visible.first,
                marks =
                    visible.map { index ->
                        chart.ordered[index.toInt()].let { (series, point) -> places[series].markOf(point) }
                    },
            ),
        ring = Stroke(text.pixels(RING_WIDTH)),
        reach = text.pixels(TOUCH_DISTANCE),
    )
}
