package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.SERIES_COLORS

private const val PERCENT = 100f
private const val POINT_LINE_FACTOR = 2
private val MIN_LINE_WIDTH = 1.5.dp
private val POINT_BASE = 3.dp
private val BAR_CORNER = 3.dp
private val DASH = 6.dp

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
    val series = layout.axes.flatMap { it.axis.drawnSeries }
    clipRect(
        left = area.left - margin,
        top = area.top - margin,
        right = area.right + margin,
        bottom = area.bottom + margin,
    ) {
        series.zip(layout.shapes).forEach { (single, shape) -> drawSeries(single, shape, colors) }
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
    drawBars(shape.bars, color, opacity)
    if (series.style.lineWidth > 0) drawPath(shape.line, color, style = series.lineStroke(this))
    val diameter = POINT_BASE.toPx() + POINT_LINE_FACTOR.dp.toPx() * series.style.lineWidth
    shape.points.forEach { point -> drawCircle(color, radius = diameter / 2, center = point) }
}

// All bars of a series have the same width.
internal fun DrawScope.drawBars(
    bars: List<Rect>,
    color: Color,
    opacity: Float,
) {
    val width = bars.firstOrNull()?.width ?: return
    val corner = CornerRadius(minOf(a = BAR_CORNER.toPx(), b = width / 2))
    val line = minOf(a = MIN_LINE_WIDTH.toPx(), b = width / 2)
    val outline = Stroke(line)
    val inside = Offset(x = line / 2, y = line / 2)
    bars.forEach { bar ->
        if (opacity > 0) {
            drawRoundRect(color = color, topLeft = bar.topLeft, size = bar.size, cornerRadius = corner, alpha = opacity)
        }
        drawRoundRect(
            color = color,
            topLeft = bar.topLeft + inside,
            size = Size(width = bar.width - line, height = bar.height - line),
            cornerRadius = corner,
            style = outline,
        )
    }
}

/** The line of a series, which also is its mark in the legend. */
internal fun ChartSeries.lineStroke(scope: DrawScope): Stroke =
    with(scope) {
        val dash = DASH.toPx()
        Stroke(
            width = maxOf(a = style.lineWidth.dp, b = MIN_LINE_WIDTH).toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (color.hasDashes()) PathEffect.dashPathEffect(floatArrayOf(dash, dash)) else null,
        )
    }

/** More series than colours need another difference. */
internal fun ChartColor.hasDashes(): Boolean = this is ChartColor.Slot && index >= SERIES_COLORS

/** The line of the cursor, and a point on each series that has a value there. */
internal fun DrawScope.drawCursor(
    x: Float,
    points: List<Pair<Offset, Color>>,
    layout: PlotLayout,
    colors: ChartColors,
) {
    drawCursorLine(x = x, area = layout.frame.area, color = colors.quietText, width = MIN_LINE_WIDTH)
    points.forEach { (point, color) ->
        drawCircle(colors.surface, radius = DASH.toPx(), center = point)
        drawCircle(color, radius = OVERFLOW.toPx(), center = point)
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
