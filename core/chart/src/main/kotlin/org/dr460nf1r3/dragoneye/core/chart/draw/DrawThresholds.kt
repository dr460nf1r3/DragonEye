package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.format.severityOf
import org.dr460nf1r3.dragoneye.core.chart.math.Bounds
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.ThresholdStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds

private const val AREA_ALPHA = 0.15f
private const val TRANSPARENT = "transparent"
private val LINE_WIDTH = 1.5.dp
private val DASH = 8.dp
private val MARK = 10.dp

/** The height of the shape at the end of a line, or nothing without a line. */
internal val AxisLayout.thresholdMark: Dp
    get() = if (hasThresholdLines && linesOf(thresholds).any { values.scale.bounds.has(it.start) }) MARK else 0.dp

private val AxisLayout.hasThresholdLines: Boolean
    get() = axis.thresholdStyle != ThresholdStyle.AREA

/**
 * The first step has no line, because it has no lower end. Each line has the shape of its meaning at the end.
 * A drawing that has a [turn] of its own gives the turn of the shapes back.
 * Ported from packages/grafana-ui/src/components/uPlot/config/UPlotThresholds.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun DrawScope.drawThresholds(
    layout: PlotLayout,
    colors: ChartColors,
    turn: Float = 0f,
) {
    layout.axes.forEach { axis ->
        val steps = axis.thresholds
        if (axis.axis.thresholdStyle != ThresholdStyle.LINE) {
            steps.forEachIndexed { index, step ->
                drawArea(step = step, next = steps.getOrNull(index + 1), axis = axis, layout = layout, colors = colors)
            }
        }
        if (axis.hasThresholdLines) {
            linesOf(steps).forEach { step ->
                drawStart(step = step, axis = axis, layout = layout, colors = colors, turn = turn)
            }
        }
    }
}

// Below a transparent step a threshold is an upper limit, so its line has the colour of the step before it.
private fun linesOf(steps: List<Thresholds.Step>): List<Thresholds.Step> {
    val transparent = steps.indexOfLast { it.color == TRANSPARENT }
    val lines =
        steps.zipWithNext().mapIndexed { index, (previous, step) ->
            if (transparent > index) step.copy(color = previous.color) else step
        }
    return lines.filter { it.color != TRANSPARENT }
}

private fun DrawScope.drawArea(
    step: Thresholds.Step,
    next: Thresholds.Step?,
    axis: AxisLayout,
    layout: PlotLayout,
    colors: ChartColors,
) {
    val area = layout.frame.area
    val scale = axis.values.scale
    val range = scale.bounds.run { min..max }
    val bottom = layout.frame.yOf((step.start ?: range.start).coerceIn(range), scale)
    val top = layout.frame.yOf((next?.start ?: range.endInclusive).coerceIn(range), scale)
    if (step.color != TRANSPARENT && top < bottom) {
        drawRect(
            color = colors.colorOf(severityOf(step.color)),
            topLeft = Offset(x = area.left, y = top),
            size = Size(width = area.width, height = bottom - top),
            alpha = AREA_ALPHA,
        )
    }
}

private fun DrawScope.drawStart(
    step: Thresholds.Step,
    axis: AxisLayout,
    layout: PlotLayout,
    colors: ChartColors,
    turn: Float,
) {
    val area = layout.frame.area
    val start = step.start?.takeIf(axis.values.scale.bounds::has) ?: return
    val y = layout.frame.yOf(start, axis.values.scale)
    val severity = severityOf(step.color)
    val dash = PathEffect.dashPathEffect(floatArrayOf(DASH.toPx(), DASH.toPx() / 2))
    val color = colors.colorOf(severity)
    drawLine(
        color = color,
        start = Offset(x = area.left, y = y),
        end = Offset(x = area.right, y = y),
        strokeWidth = LINE_WIDTH.toPx(),
        pathEffect = dash,
    )
    val center = Offset(x = area.right - MARK.toPx() / 2, y = y)
    rotate(turn, center) {
        drawSeverityMark(severity = severity, color = color, center = center, diameter = MARK.toPx())
    }
}

private fun Bounds.has(value: Double?) = value != null && value in min..max
