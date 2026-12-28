package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace

private const val SELECTION_GAP = 5f
private const val FULL_CIRCLE = 360f
private const val TOP = -90f
private val LEAST_LINE = 1.dp

/** Draws in units of the plane. */
internal fun DrawScope.drawNode(
    look: NodeLook,
    emphasis: Emphasis,
    place: PlanePlace,
    pen: PlanePen,
) {
    val node = look.drawn.node
    val center = look.drawn.center
    val least = LEAST_LINE.toPx() / place.view.scale
    val fill = if (node.isHighlighted) pen.colors.highlight else pen.colors.surface
    drawCircle(fill, radius = node.radius, center = center)
    if (emphasis == Emphasis.SELECTED) {
        drawCircle(
            color = pen.colors.selection,
            radius = node.radius + node.ring + SELECTION_GAP / 2 + least,
            center = center,
            style = Stroke(2 * least),
        )
    }
    drawRing(node = node, center = center, width = node.ring.coerceAtLeast(least), pen = pen, alpha = emphasis.alpha)
    val inside = pen.colors.textOn(area = fill, wanted = pen.colors.text).copy(alpha = emphasis.alpha)
    look.drawn.icon?.run { drawIcon(look.iconArea, inside) }
    with(pen) {
        look.values.forEach { write(placed = it, place = place, color = inside) }
        write(placed = look.name, place = place, color = colors.text.copy(alpha = emphasis.alpha))
        write(placed = look.subtitle, place = place, color = colors.quietText.copy(alpha = emphasis.alpha))
    }
}

// The arcs start at the top, and the part of the circle without an arc stays empty.
private fun DrawScope.drawRing(
    node: Graph.Node,
    center: Offset,
    width: Float,
    pen: PlanePen,
    alpha: Float,
) {
    val style = Stroke(width)
    if (node.arcs.isEmpty()) {
        val color = node.color?.let(pen::markOf) ?: pen.colors.line
        drawCircle(color = color, radius = node.radius, center = center, alpha = alpha, style = style)
    }
    var start = TOP
    node.arcs.forEach { arc ->
        val sweep = arc.share * FULL_CIRCLE
        drawArc(
            color = pen.markOf(arc.color),
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = center - Offset(x = node.radius, y = node.radius),
            size = Size(width = 2 * node.radius, height = 2 * node.radius),
            alpha = alpha,
            style = style,
        )
        start += sweep
    }
}

/** Draws in units of the plane. */
internal fun DrawScope.drawEdge(
    look: EdgeLook,
    emphasis: Emphasis,
    place: PlanePlace,
    pen: PlanePen,
) {
    val edge = look.drawn.edge
    val isSelected = emphasis == Emphasis.SELECTED
    val color = edge.color(pen, isSelected)
    val wide = edge.thickness.plusIf(isSelected).plusIf(edge.isHighlighted)
    val style = Stroke(width = wide.coerceAtLeast(LEAST_LINE.toPx() / place.view.scale), pathEffect = look.dashes)
    drawPath(path = look.line, color = color, alpha = emphasis.alpha, style = style)
    drawPath(look.arrow, color, alpha = emphasis.alpha)
    with(pen) {
        write(
            placed = look.label,
            place = place,
            color = colors.text.copy(alpha = emphasis.alpha),
            area = colors.surface,
        )
    }
}

private fun Float.plusIf(isMore: Boolean) = if (isMore) this + 1 else this

private fun Graph.Edge.color(
    pen: PlanePen,
    isSelected: Boolean,
): Color =
    when {
        isSelected -> pen.colors.selection
        color != null -> pen.markOf(color)
        isHighlighted -> pen.markOf(HIGHLIGHT)
        else -> pen.colors.line
    }

private val HIGHLIGHT = MarkColor.named("red")
