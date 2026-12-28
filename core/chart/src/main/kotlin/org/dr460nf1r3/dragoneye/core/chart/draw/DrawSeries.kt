package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.math.valueNear
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.SERIES_COLORS

private const val PERCENT = 100f
private const val POINT_LINE_FACTOR = 2
private val MIN_LINE_WIDTH = 1.5.dp
private val POINT_BASE = 3.dp
private val DASH = 6.dp

/** A cursor also shows a value that is a little beside it, as in Grafana. */
internal val CURSOR_DISTANCE = 15.dp

// The background on each side of the cursor.
private val EDGE_WIDTH = 1.dp

// A round cap is outside the plot at the first and the last sample.
private val OVERFLOW = 4.dp

internal fun DrawScope.drawAllSeries(
    layout: PlotLayout,
    colors: ChartColors,
) {
    val area = layout.frame.area
    val margin = OVERFLOW.toPx()
    clipRect(
        left = area.left - margin,
        top = area.top - margin,
        right = area.right + margin,
        bottom = area.bottom + margin,
    ) {
        var index = 0
        layout.axes.forEach { axis ->
            axis.axis.drawnSeries.forEach { series -> drawSeries(series, layout.shapes[index++], colors) }
        }
    }
}

private fun DrawScope.drawSeries(
    series: ChartSeries,
    shape: SeriesShape,
    colors: ChartColors,
) {
    val color = colors.colorOf(series.color)
    val opacity = series.style.fillOpacity / PERCENT
    if (opacity > 0) drawPath(shape.area, color, alpha = opacity)
    if (opacity > 0) drawPath(shape.bars.fill, color, alpha = opacity)
    drawPath(shape.bars.outline, color)
    if (series.style.lineWidth > 0) drawPath(shape.line, color, style = shape.stroke)
    val diameter = POINT_BASE.toPx() + POINT_LINE_FACTOR.dp.toPx() * series.style.lineWidth
    shape.points.forEach { point -> drawCircle(color, radius = diameter / 2, center = point) }
}

/** The line of a series. */
internal fun ChartSeries.lineStroke(text: PlotText): Stroke {
    val dash = text.pixels(DASH)
    return Stroke(
        width = text.pixels(maxOf(a = style.lineWidth.dp, b = MIN_LINE_WIDTH)),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
        pathEffect = if (color.hasDashes()) PathEffect.dashPathEffect(floatArrayOf(dash, dash)) else null,
    )
}

/** More series than colours need another difference. */
internal fun ChartColor.hasDashes(): Boolean = this is ChartColor.Slot && index >= SERIES_COLORS

/** The line of the cursor at the [time], and a point on each series that has a value there. */
internal fun DrawScope.drawCursor(
    time: Long,
    layout: PlotLayout,
    colors: ChartColors,
) {
    val area = layout.frame.area
    val distance = layout.frame.milliseconds(CURSOR_DISTANCE.toPx())
    val x = layout.frame.xOf(time)
    drawCursorLine(x = x, area = area, color = colors.quietText, width = MIN_LINE_WIDTH)
    layout.axes.forEach { axis ->
        axis.axis.drawnSeries.forEach { series ->
            val top =
                series.extents.valueNear(time, distance)?.run { top.takeIf { it.isFinite() } }
            val y = top?.let { layout.frame.yOf(it, axis.values.scale) }
            if (y != null && y in area.top..area.bottom) {
                drawCircle(colors.surface, radius = DASH.toPx(), center = Offset(x, y))
                drawCircle(colors.colorOf(series.color), radius = OVERFLOW.toPx(), center = Offset(x, y))
            }
        }
    }
}

/** The line of the cursor above filled blocks, where it needs an edge to be visible on each colour. */
internal fun DrawScope.drawCursorOnBlocks(
    x: Float,
    area: Rect,
    colors: ChartColors,
) {
    drawCursorLine(x = x, area = area, color = colors.surface, width = MIN_LINE_WIDTH + EDGE_WIDTH * 2)
    drawCursorLine(x = x, area = area, color = colors.text, width = MIN_LINE_WIDTH)
}

private fun DrawScope.drawCursorLine(
    x: Float,
    area: Rect,
    color: Color,
    width: Dp,
) {
    drawLine(color = color, start = Offset(x, area.top), end = Offset(x, area.bottom), strokeWidth = width.toPx())
}
