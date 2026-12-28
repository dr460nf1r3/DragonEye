package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Arrow
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasConnection.Style
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.cut
import org.dr460nf1r3.dragoneye.core.diagram.plane.drawArrow
import org.dr460nf1r3.dragoneye.core.diagram.plane.pathOf

/** The length of an arrow for a line that is one unit wide. */
internal const val ARROW_LENGTH: Float = 10f
private const val ARROW_HALF = 0.35f
private const val OVERLAP = 0.9f
private const val DASH = 8f
private const val DOT = 3f
private val LEAST_LINE = 1.dp

/**
 * The arrow and the dashes are ported from
 * public/app/plugins/panel/canvas/components/connections/ConnectionSVG.tsx of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun DrawScope.drawLine(
    line: DrawnLine,
    place: PlanePlace,
    pen: PlanePen,
) {
    val scale = place.view.scale
    val width = (line.width * scale).coerceAtLeast(LEAST_LINE.toPx())
    val color = line.color?.let(pen.colors::markOf) ?: pen.colors.text
    val arrow = width * ARROW_LENGTH
    val points = line.points.map(place::toScreen)
    val hasStart = line.arrow == Arrow.REVERSE || line.arrow == Arrow.BOTH
    val hasEnd = line.arrow == Arrow.FORWARD || line.arrow == Arrow.BOTH
    val rest =
        points.cut(start = if (hasStart) arrow * OVERLAP else 0f, end = if (hasEnd) arrow * OVERLAP else 0f)
    val dash =
        when (line.style) {
            Style.SOLID -> null
            Style.DASHED -> DASH * scale
            Style.DOTTED -> DOT * scale
        }
    drawPath(
        path = pathOf(rest),
        color = color,
        style =
            Stroke(width = width, pathEffect = dash?.let { PathEffect.dashPathEffect(floatArrayOf(it, it)) }),
    )
    if (hasEnd) {
        drawArrow(
            tail = points.cut(start = 0f, end = arrow).ifEmpty { points }.last(),
            tip = points.last(),
            spread = ARROW_HALF,
            color = color,
        )
    }
    if (hasStart) {
        drawArrow(
            tail = points.cut(start = arrow, end = 0f).ifEmpty { points }.first(),
            tip = points.first(),
            spread = ARROW_HALF,
            color = color,
        )
    }
}
