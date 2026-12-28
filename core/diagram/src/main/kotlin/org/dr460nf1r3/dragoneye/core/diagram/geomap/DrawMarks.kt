package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.onPlane

private val BORDER = 1.5.dp
private val CHOSEN = 2.dp
private const val DOT = 0.4f

internal fun DrawScope.drawMarks(
    marks: ShownMarks,
    place: PlanePlace,
    pen: PlanePen,
) {
    val shown = marks.visibleIn(place)
    shown.forEach { drawMark(it, place, pen) }
    val labels = MapLabels(pen)
    shown.forEach { mark ->
        val space = if (mark.color == null) 0f else mark.radius.dp.toPx()
        with(labels) { write(text = mark.text, label = mark.look.label, at = place.toScreen(mark.at), space = space) }
    }
}

private fun DrawScope.drawMark(
    mark: MapMark,
    place: PlanePlace,
    pen: PlanePen,
) {
    val color = pen.markOf(mark.color ?: return)
    val radius = mark.radius.dp.toPx()
    val center = place.toScreen(mark.at) + mark.look.side * radius
    val border = BORDER.toPx().coerceAtMost(radius)
    val stroke = pen.strokes.withWidth(border)
    when (val symbol = mark.look.symbol) {
        MapSymbol.Disc -> {
            drawCircle(color = color, radius = radius, center = center, alpha = mark.look.opacity)
            drawCircle(color = color, radius = radius - border / 2, center = center, style = stroke)
        }

        MapSymbol.Square -> {
            rotate(mark.rotation, pivot = center) {
                val area = Rect(center, radius)
                drawRect(color = color, topLeft = area.topLeft, size = area.size, alpha = mark.look.opacity)
                val inner = area.deflate(border / 2)
                drawRect(color = color, topLeft = inner.topLeft, size = inner.size, style = stroke)
            }
        }

        MapSymbol.Target -> {
            drawCircle(pen.colors.surface, radius = radius, center = center)
            drawCircle(color = color, radius = radius - border / 2, center = center, style = stroke)
            drawCircle(color, radius = radius * DOT, center = center)
        }

        is MapSymbol.Icon -> {
            rotate(mark.rotation, pivot = center) { with(symbol.icon) { drawIcon(Rect(center, radius), color) } }
        }
    }
}

/** A ring around the place that the user touched, or a wider line. */
internal fun DrawScope.drawChosen(
    area: PlaneArea,
    place: PlanePlace,
    pen: PlanePen,
) {
    val width = CHOSEN.toPx()
    val color = pen.colors.selection
    if (area is PlaneArea.Line) {
        onPlane(place) { drawPath(area.path, color, style = pen.strokes.withWidth(2 * width / place.view.scale)) }
    } else {
        val radius = (area as? PlaneArea.Mark)?.radius ?: 0f
        drawCircle(
            color = color,
            radius = radius.dp.toPx() + 2 * width,
            center = place.toScreen(area.middle),
            style = pen.strokes.withWidth(width),
        )
    }
}
