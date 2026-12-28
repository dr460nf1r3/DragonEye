package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.event.AlertMark
import org.dr460nf1r3.dragoneye.core.chart.event.AnnotationMark
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.event.markColor
import org.dr460nf1r3.dragoneye.core.chart.event.regionBox
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.status.alertLook

private const val AREA_ALPHA = 0.12f
private val ROW = 14.dp
private val MARK = 10.dp
private val EDGE = 1.dp
private val DASH = 4.dp

/** The space between the plot and the labels of the time. A chart without a mark has none. */
internal fun Density.eventStripHeight(marks: EventMarks): Float = ROW.toPx() * marks.rows

/** The areas and the lines in the plot. Above blocks that fill the plot there are [onlyLines]. */
internal fun DrawScope.drawEvents(
    marks: EventMarks,
    frame: PlotFrame,
    colors: ChartColors,
    onlyLines: Boolean = false,
) {
    if (!onlyLines) {
        marks.alerts.filter { it.isFiring }.forEach { alert ->
            drawArea(alert.start..alert.end, frame, colors.colorOf(alert.severity))
        }
        marks.annotations.forEach { annotation ->
            annotation.end?.let { drawArea(annotation.start..it, frame, colors.colorOf(annotation.color)) }
        }
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(DASH.toPx(), DASH.toPx()))
    marks.annotations.forEach { annotation ->
        listOfNotNull(annotation.start, annotation.end)
            .filter { it in frame.window }
            .forEach { time ->
                if (onlyLines) drawEventLine(time = time, frame = frame, color = colors.surface, dash = null)
                drawEventLine(time = time, frame = frame, color = colors.colorOf(annotation.color), dash = dash)
            }
    }
}

private fun DrawScope.drawArea(
    times: LongRange,
    frame: PlotFrame,
    color: Color,
) {
    val left = frame.xOf(times.first).coerceAtLeast(frame.area.left)
    val right = frame.xOf(times.last).coerceAtMost(frame.area.right)
    drawRect(
        color = color,
        topLeft = Offset(x = left, y = frame.area.top),
        size = Size(width = right - left, height = frame.area.height),
        alpha = AREA_ALPHA,
    )
}

// The edge around a line has no dash.
private fun DrawScope.drawEventLine(
    time: Long,
    frame: PlotFrame,
    color: Color,
    dash: PathEffect?,
) {
    val x = frame.xOf(time)
    drawLine(
        color = color,
        start = Offset(x = x, y = frame.area.top),
        end = Offset(x = x, y = frame.area.bottom),
        strokeWidth = (if (dash == null) EVENT_LINE + EDGE * 2 else EVENT_LINE).toPx(),
        pathEffect = dash,
    )
}

/** The marks below the plot from the [top]. The annotations and the alerts each have their own row. */
internal fun DrawScope.drawEventStrip(
    marks: EventMarks,
    frame: PlotFrame,
    top: Float,
    colors: ChartColors,
) {
    marks.annotations.forEach { drawAnnotation(mark = it, frame = frame, top = top, color = colors.colorOf(it.color)) }
    val alertRow = if (marks.annotations.isEmpty()) top else top + ROW.toPx()
    val middle = alertRow + ROW.toPx() / 2
    marks.alerts.forEach { drawAlert(mark = it, frame = frame, middle = middle, colors = colors) }
}

private fun DrawScope.drawAnnotation(
    mark: AnnotationMark,
    frame: PlotFrame,
    top: Float,
    color: Color,
) {
    if (mark.end != null) {
        val (left, width) = boxOf(mark.start..mark.end, frame)
        drawAnnotationBar(color, Offset(x = left, y = top + ROW.toPx() / 2), width)
    } else {
        drawTriangle(tip = Offset(x = frame.xOf(mark.start), y = top + EDGE.toPx()), color = color)
    }
}

private fun DrawScope.drawAlert(
    mark: AlertMark,
    frame: PlotFrame,
    middle: Float,
    colors: ChartColors,
) {
    val color = colors.colorOf(mark.severity)
    val (left, width) = boxOf(mark.start..mark.end, frame)
    if (mark.isFiring) {
        drawRoundRect(
            color = color,
            topLeft = Offset(x = left, y = middle - BAR.toPx() / 2),
            size = Size(width = width, height = BAR.toPx()),
            cornerRadius = CornerRadius(BAR.toPx() / 2),
        )
        val center = Offset(x = left + minOf(a = width, b = MARK.toPx()) / 2, y = middle)
        drawSeverityMark(
            severity = mark.severity,
            color = colors.surface,
            center = center,
            diameter = (MARK + EDGE * 4).toPx(),
        )
        drawSeverityMark(severity = mark.severity, color = color, center = center, diameter = MARK.toPx())
    } else {
        drawPendingBar(color, Offset(x = left, y = middle), width)
    }
}

private fun DrawScope.boxOf(
    times: LongRange,
    frame: PlotFrame,
) = regionBox(
    plotWidth = frame.area.width,
    left = frame.xOf(times.first) - frame.area.left,
    right = frame.xOf(times.last) - frame.area.left,
    minimum = BAR.toPx(),
).let { it.copy(left = it.left + frame.area.left) }

/** The mark of one event in the middle of the drawing. */
internal fun DrawScope.drawEventIcon(
    event: ChartEvent,
    colors: ChartColors,
) {
    val color = colors.colorOf(event.markColor)
    when (event) {
        is ChartEvent.Annotation -> {
            if (event.end == null) {
                drawTriangle(tip = center - Offset(x = 0f, y = TRIANGLE.toPx() / 2), color = color)
            } else {
                drawAnnotationBar(color, Offset(x = 0f, y = center.y), size.width)
            }
        }

        is ChartEvent.AlertState -> {
            if (event.isFiring) {
                drawSeverityMark(
                    severity = alertLook(event.severity),
                    color = color,
                    center = center,
                    diameter = MARK.toPx(),
                )
            } else {
                drawPendingBar(color, Offset(x = 0f, y = center.y), size.width)
            }
        }
    }
}
