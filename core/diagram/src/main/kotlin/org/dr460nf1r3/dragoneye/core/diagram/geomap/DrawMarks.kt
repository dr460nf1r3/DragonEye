package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.collection.MutableLongSet
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.pathOf

private val BORDER = 1.5.dp
private val CHOSEN = 2.dp
private const val DOT = 0.4f
private const val SPOTS = 0x10000L
private const val LAST_SPOT = 0xFFFF
private const val SIGHTS = 0x100000000L
private const val LAST_SIGHT = 0xFFFFFFFFL

// Two marks with the same look and with less than this distance are not two marks for the eye.
private val SAME = 2.dp

internal fun DrawScope.drawMarks(
    marks: List<MapMark>,
    place: PlanePlace,
    pen: PlanePen,
) {
    val shown = marks.shownIn(place, pixel = SAME.toPx(), edge = (marks.maxOfOrNull { it.radius } ?: 0f).dp.toPx() * 2)
    shown.forEach { drawMark(it, place, pen) }
    val labels = MapLabels(pen)
    shown.forEach { mark ->
        val space = if (mark.color == null) 0f else mark.radius.dp.toPx()
        with(labels) { write(text = mark.text, label = mark.look.label, at = place.toScreen(mark.at), space = space) }
    }
}

/** The visible marks without those that another one covers. The [edge] is the size of the largest one in pixels. */
internal fun List<MapMark>.shownIn(
    place: PlanePlace,
    pixel: Float,
    edge: Float,
): List<MapMark> {
    val visible = place.visible.inflate(edge / place.view.scale)
    val taken = MutableLongSet(size)
    return filter { mark ->
        visible.contains(mark.at) &&
            place.toScreen(mark.at).run {
                taken.add(keyOf(column = (x / pixel).toInt(), row = (y / pixel).toInt(), sight = mark.sight))
            }
    }
}

// A window has less than 65,536 columns and rows, so a mark does not need an object as its key.
private fun keyOf(
    column: Int,
    row: Int,
    sight: Int,
): Long {
    val spot = (column and LAST_SPOT) * SPOTS + (row and LAST_SPOT)
    return spot * SIGHTS + (sight.toLong() and LAST_SIGHT)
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
    val stroke = Stroke(border)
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
        drawPath(pathOf(area.points.map(place::toScreen)), color, style = Stroke(2 * width))
    } else {
        val radius = (area as? PlaneArea.Mark)?.radius ?: 0f
        drawCircle(
            color = color,
            radius = radius.dp.toPx() + 2 * width,
            center = place.toScreen(area.middle),
            style = Stroke(width),
        )
    }
}
