package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneText
import org.dr460nf1r3.dragoneye.core.diagram.plane.pointAt

private const val NAME = 12f
private const val NAME_WIDTH = 140f
private const val NAME_GAP = 6f
private const val LINE_HEIGHT = 16f
private const val VALUE_SHARE = 1.75f
private const val LABEL = 10f
private const val LABEL_WIDTH = 80f
private const val LABEL_LINE = 14f
private const val ICON_SHARE = 0.6f
private const val SELECTION_GAP = 5f
private const val FULL_CIRCLE = 360f
private const val TOP = -90f
private const val ARROW_HALF = 0.4f
private val LEAST_LINE = 1.dp

internal fun DrawScope.drawNode(
    drawn: DrawnNode,
    place: PlanePlace,
    pen: PlanePen,
    isSelected: Boolean,
    alpha: Float,
) {
    val node = drawn.node
    val scale = place.view.scale
    val center = place.toScreen(drawn.center)
    val ring = (node.ring * scale).coerceAtLeast(LEAST_LINE.toPx())
    val fill = if (node.isHighlighted) pen.colors.highlight else pen.colors.surface
    drawCircle(fill, radius = node.radius * scale, center = center)
    if (isSelected) {
        val radius = (node.radius + node.ring + SELECTION_GAP / 2) * scale + LEAST_LINE.toPx()
        drawCircle(
            color = pen.colors.selection,
            radius = radius,
            center = center,
            style = Stroke(2 * LEAST_LINE.toPx()),
        )
    }
    drawRing(node = node, center = center, radius = node.radius * scale, width = ring, pen = pen, alpha = alpha)
    if (drawn.icon == null) {
        writeValues(drawn = drawn, place = place, pen = pen, alpha = alpha)
    } else {
        val area = Rect(center, node.radius * ICON_SHARE * scale)
        with(drawn.icon) {
            drawIcon(area, pen.colors.textOn(area = fill, wanted = pen.colors.text).copy(alpha = alpha))
        }
    }
    val below = drawn.center + Offset(x = 0f, y = node.radius + NAME_GAP)
    with(pen) {
        val text = colors.text.copy(alpha = alpha)
        val quiet = colors.quietText.copy(alpha = alpha)
        write(
            text = PlaneText(text = drawn.name, size = NAME, width = NAME_WIDTH),
            at = below,
            place = place,
            color = text,
        )
        write(
            text = PlaneText(text = node.subtitle, size = NAME, width = NAME_WIDTH),
            at = below + Offset(x = 0f, y = LINE_HEIGHT),
            place = place,
            color = quiet,
        )
    }
}

private fun DrawScope.writeValues(
    drawn: DrawnNode,
    place: PlanePlace,
    pen: PlanePen,
    alpha: Float,
) {
    val values = listOf(drawn.node.main, drawn.node.secondary).filter { it.isNotEmpty() }
    val area = if (drawn.node.isHighlighted) pen.colors.highlight else pen.colors.surface
    val color = pen.colors.textOn(area, pen.colors.text).copy(alpha = alpha)
    val top = drawn.center.y - values.size * LINE_HEIGHT / 2
    values.forEachIndexed { index, value ->
        val at = Offset(x = drawn.center.x, y = top + index * LINE_HEIGHT)
        with(pen) {
            write(
                text = PlaneText(text = value, size = NAME, width = drawn.node.radius * VALUE_SHARE),
                at = at,
                place = place,
                color = color,
            )
        }
    }
}

// The arcs start at the top, and the part of the circle without an arc stays empty.
private fun DrawScope.drawRing(
    node: Graph.Node,
    center: Offset,
    radius: Float,
    width: Float,
    pen: PlanePen,
    alpha: Float,
) {
    if (node.arcs.isEmpty()) {
        val color = node.color?.let(pen.colors::markOf) ?: pen.colors.line
        drawCircle(color = color, radius = radius, center = center, alpha = alpha, style = Stroke(width))
    }
    var start = TOP
    node.arcs.forEach { arc ->
        val sweep = arc.share * FULL_CIRCLE
        drawArc(
            color = pen.colors.markOf(arc.color),
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = center - Offset(x = radius, y = radius),
            size = Size(width = 2 * radius, height = 2 * radius),
            alpha = alpha,
            style = Stroke(width),
        )
        start += sweep
    }
}

internal fun DrawScope.drawEdge(
    drawn: DrawnEdge,
    place: PlanePlace,
    pen: PlanePen,
    isSelected: Boolean,
    alpha: Float,
) {
    val points = drawn.line.map(place::toScreen)
    if (points.size < 2) return
    val edge = drawn.edge
    val scale = place.view.scale
    val more = listOf(isSelected, edge.isHighlighted).count { it }
    val color = edge.color(pen, isSelected)
    val path =
        Path().apply { points.forEachIndexed { index, point -> if (index == 0) moveTo(point) else lineTo(point) } }
    drawPath(
        path = path,
        color = color,
        alpha = alpha,
        style =
            Stroke(
                width = ((edge.thickness + more) * scale).coerceAtLeast(LEAST_LINE.toPx()),
                pathEffect =
                    if (edge.dashes.isEmpty()) {
                        null
                    } else {
                        PathEffect.dashPathEffect(FloatArray(edge.dashes.size) { edge.dashes[it] * scale })
                    },
            ),
    )
    drawArrow(
        from = points[points.size - 2],
        end = points.last(),
        length = drawn.arrow * scale,
        color = color,
        alpha = alpha,
    )
    val labels = listOf(edge.main, edge.secondary).filter { it.isNotEmpty() }
    val middle = drawn.line.pointAt(share = 0.5f) - Offset(x = 0f, y = labels.size * LABEL_LINE / 2)
    with(pen) {
        val text =
            PlaneText(
                text = labels.joinToString("\n"),
                size = LABEL,
                width = LABEL_WIDTH,
                lines = labels.size.coerceAtLeast(1),
            )
        write(text = text, at = middle, place = place, color = colors.text.copy(alpha = alpha), area = colors.surface)
    }
}

private fun Graph.Edge.color(
    pen: PlanePen,
    isSelected: Boolean,
): Color =
    when {
        isSelected -> pen.colors.selection
        color != null -> pen.colors.markOf(color)
        isHighlighted -> pen.colors.markOf(HIGHLIGHT)
        else -> pen.colors.line
    }

private val HIGHLIGHT = MarkColor.named("red")

private fun DrawScope.drawArrow(
    from: Offset,
    end: Offset,
    length: Float,
    color: Color,
    alpha: Float,
) {
    val way = end - from
    if (way.getDistance() == 0f) return
    val along = way / way.getDistance()
    val side = Offset(x = -along.y, y = along.x) * length * ARROW_HALF
    val arrow =
        Path().apply {
            moveTo(end + along * length)
            lineTo(end + side)
            lineTo(end - side)
            close()
        }
    drawPath(arrow, color, alpha = alpha)
}

private fun Path.moveTo(point: Offset) = moveTo(x = point.x, y = point.y)

private fun Path.lineTo(point: Offset) = lineTo(x = point.x, y = point.y)
