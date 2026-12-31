package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.event.EventMarks
import org.dr460nf1r3.dragoneye.core.chart.event.markColor
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.look.alertLook

private const val AREA_ALPHA = 0.12f

/** The space between the plot and the labels of the time. It has the marks of the annotations and of the alerts. */
internal val EVENT_STRIP = 20.dp
private val ANNOTATION_MIDDLE = 5.5.dp
private val ALERT_MIDDLE = 13.5.dp

/**
 * The same for all marks and also for none, so the plot stays where it is when they arrive. A chart that cannot have
 * events has null and no space.
 */
internal val EventMarks?.stripHeight: Dp get() = if (this == null) 0.dp else EVENT_STRIP

/** The areas and the lines in the plot. Above blocks that fill the [plot] there are only lines with an [edge]. */
internal fun DrawScope.drawEvents(
    scene: EventScene,
    plot: Rect,
    edge: Color? = null,
) {
    if (edge == null) scene.areas.eachItem { drawArea(it, plot) }
    scene.lines.eachItem { line ->
        if (edge != null) drawEventLine(x = line.x, plot = plot, color = edge, dash = null)
        drawEventLine(x = line.x, plot = plot, color = line.color, dash = scene.strokes.dash)
    }
}

private fun DrawScope.drawArea(
    area: EventScene.Bar,
    plot: Rect,
) = drawRect(
    color = area.color,
    topLeft = Offset(x = area.left, y = plot.top),
    size = Size(width = area.width, height = plot.height),
    alpha = AREA_ALPHA,
)

// The edge around a line has no dash.
private fun DrawScope.drawEventLine(
    x: Float,
    plot: Rect,
    color: Color,
    dash: PathEffect?,
) = drawLine(
    color = color,
    start = Offset(x = x, y = plot.top),
    end = Offset(x = x, y = plot.bottom),
    strokeWidth = (if (dash == null) EVENT_LINE + EVENT_EDGE * 2 else EVENT_LINE).toPx(),
    pathEffect = dash,
)

/** The marks below the plot from the [top]. The annotations and the alerts each have their own place. */
internal fun DrawScope.drawEventStrip(
    scene: EventScene,
    top: Float,
    surface: Color,
) {
    val annotationMiddle = top + ANNOTATION_MIDDLE.toPx()
    scene.ranges.eachItem { drawAnnotationBar(it.color, Offset(x = it.left, y = annotationMiddle), it.width) }
    translate(top = top) { scene.points.eachItem { drawPath(it.path, it.color) } }
    val alertMiddle = top + ALERT_MIDDLE.toPx()
    scene.alerts.eachItem {
        drawAlert(alert = it, middle = alertMiddle, pendingLine = scene.strokes.pending, surface = surface)
    }
}

private fun DrawScope.drawAlert(
    alert: EventScene.Alert,
    middle: Float,
    pendingLine: Stroke,
    surface: Color,
) {
    val (left, width, color) = alert.bar
    if (alert.isFiring) {
        drawRoundRect(
            color = color,
            topLeft = Offset(x = left, y = middle - BAR.toPx() / 2),
            size = Size(width = width, height = BAR.toPx()),
            cornerRadius = CornerRadius(BAR.toPx() / 2),
        )
        val center = Offset(x = left + minOf(a = width, b = EVENT_MARK.toPx()) / 2, y = middle)
        drawCentered(
            outline = alert.edge,
            color = surface,
            center = center,
            diameter = (EVENT_MARK + EVENT_EDGE * 4).toPx(),
        )
        drawCentered(outline = alert.outline, color = color, center = center, diameter = EVENT_MARK.toPx())
    } else {
        drawPendingBar(color = color, start = Offset(x = left, y = middle), width = width, line = pendingLine)
    }
}

// An iterator for each frame would be work for the garbage collector.
private inline fun <T> List<T>.eachItem(draw: (T) -> Unit) {
    for (index in indices) draw(this[index])
}

// A path is only scaled when it is drawn, so the shape exists once.
private val TRIANGLE_SHAPE = Path().apply { addTriangle(x = 0f, top = 0f, side = 1f) }

private fun DrawScope.drawTriangle(color: Color) {
    val side = TRIANGLE.toPx()
    withTransform({
        translate(left = center.x, top = center.y - side / 2)
        scale(scaleX = side, scaleY = side, pivot = Offset.Zero)
    }) {
        drawPath(TRIANGLE_SHAPE, color)
    }
}

/** The mark of one event in the middle of the drawing. The [pendingLine] is for an alert that is not firing. */
internal fun DrawScope.drawEventIcon(
    event: ChartEvent,
    colors: ChartColors,
    pendingLine: Stroke,
) {
    val color = colors.colorOf(event.markColor)
    when (event) {
        is ChartEvent.Annotation -> {
            if (event.end == null) {
                drawTriangle(color)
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
                    diameter = EVENT_MARK.toPx(),
                )
            } else {
                drawPendingBar(
                    color = color,
                    start = Offset(x = 0f, y = center.y),
                    width = size.width,
                    line = pendingLine,
                )
            }
        }
    }
}
