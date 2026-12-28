package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.XyStyle
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors

private const val PERCENT = 100f
private const val SELECTION_ALPHA = 0.4f

// A pale point on a pale background needs an edge, also if the dashboard gives it none.
private val THINNEST_OUTLINE = 1.dp
private val SELECTION_GAP = 2.dp
private val SELECTION_WIDTH = 2.dp

/**
 * The points of an XY chart, and the lines above them.
 * Ported from drawBubblesFactory in public/app/plugins/panel/xychart/scatter.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawXyPoints(
    layout: XyLayout,
    colors: Map<ChartColor, Color>,
) {
    clipRect(layout.area) {
        layout.series.forEach { drawMarks(it, colors) }
    }
}

internal fun DrawScope.drawMarks(
    series: XyMarks,
    colors: Map<ChartColor, Color>,
) {
    val outline = Stroke(maxOf(a = series.style.outlineWidth.dp, b = THINNEST_OUTLINE).toPx())
    if (series.style.hasPoints) {
        series.points.forEach {
            drawPoint(point = it, style = series.style, color = colors.getValue(it.color), outline = outline)
        }
    }
    if (series.style.lineWidth > 0) {
        drawPath(path = series.line, color = colors.getValue(series.color), style = series.style.stroke(this))
    }
}

private fun DrawScope.drawPoint(
    point: XyMark,
    style: XyStyle,
    color: Color,
    outline: Stroke,
) {
    if (style.fillOpacity > 0) drawMark(point, style.isSquare, color.copy(alpha = style.fillOpacity / PERCENT))
    drawMark(point = point, isSquare = style.isSquare, color = color, drawing = outline)
}

private fun DrawScope.drawMark(
    point: XyMark,
    isSquare: Boolean,
    color: Color,
    drawing: DrawStyle = Fill,
) {
    if (isSquare) {
        val corner = point.center - Offset(x = point.radius, y = point.radius)
        drawRect(
            color = color,
            topLeft = corner,
            size = Size(width = point.radius * 2, height = point.radius * 2),
            style = drawing,
        )
    } else {
        drawCircle(color = color, radius = point.radius, center = point.center, style = drawing)
    }
}

private fun XyStyle.stroke(scope: DrawScope): Stroke =
    with(scope) {
        val once = line.dashes.map { it.dp.toPx() }
        val dashes = if (once.size % 2 == 0) once else once + once
        Stroke(
            width = lineWidth.dp.toPx(),
            cap = if (line.isDotted) StrokeCap.Round else StrokeCap.Butt,
            join = StrokeJoin.Round,
            pathEffect = if (dashes.isEmpty()) null else PathEffect.dashPathEffect(dashes.toFloatArray()),
        )
    }

/** A ring around the point whose values the user reads. */
internal fun DrawScope.drawSelection(
    point: XyMark,
    layout: XyLayout,
    colors: ChartColors,
) {
    clipRect(layout.area) {
        val radius = point.radius + SELECTION_GAP.toPx()
        drawCircle(color = colors.surface, radius = point.radius, center = point.center, alpha = SELECTION_ALPHA)
        drawCircle(color = colors.text, radius = radius, center = point.center, style = Stroke(SELECTION_WIDTH.toPx()))
    }
}

private fun DrawScope.clipRect(
    area: Rect,
    draw: DrawScope.() -> Unit,
) {
    clipRect(left = area.left, top = area.top, right = area.right, bottom = area.bottom, block = draw)
}
