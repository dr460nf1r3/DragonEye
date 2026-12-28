package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.XyPoint
import org.dr460nf1r3.dragoneye.core.chart.data.XyPoints

internal class PointPlaces(
    private val points: XyPoints,
    layout: PlotLayout,
    private val text: PlotText,
) {
    private val frame = layout.frame
    private val scale = layout.axes.first { it.axis.key == points.line.axis }.run { values.scale }

    fun markOf(point: XyPoint): XyMark =
        XyMark(
            center = Offset(x = frame.xOf(point.place), y = frame.yOf(point.value, scale)),
            radius = text.pixels(point.diameter.dp) / 2,
            color = point.color,
        )

    fun marks(): XyMarks {
        val all = points.points.map(::markOf)
        val line = Path()
        if (points.style.lineWidth > 0) {
            all.map { it.center }.forEachIndexed { index, (x, y) ->
                if (index == 0) line.moveTo(x = x, y = y) else line.lineTo(x = x, y = y)
            }
        }
        return XyMarks(
            style = points.style,
            color = points.series.ownColor,
            points = all.filter { it.center.x in frame.area.left - it.radius..frame.area.right + it.radius },
            line = line,
            stroke = points.style.stroke(text),
            outline = points.style.outline(text),
        )
    }
}
