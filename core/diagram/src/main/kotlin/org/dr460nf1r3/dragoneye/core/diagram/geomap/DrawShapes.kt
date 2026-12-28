package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.onPlane

private val BORDER = 0.75.dp

/** The countries, which are only there to find a place. */
internal fun DrawScope.drawLand(
    land: List<MapShape>,
    place: PlanePlace,
    pen: PlanePen,
) {
    drawShown(land, place) { shape ->
        drawPath(shape.path, pen.colors.ground)
        drawPath(shape.path, pen.colors.line, style = Stroke(BORDER.toPx() / place.view.scale))
    }
}

/** An area can be transparent, but its border cannot, so it always has enough contrast. */
internal fun DrawScope.drawShapes(
    shapes: List<MapShape>,
    place: PlanePlace,
    pen: PlanePen,
) {
    drawShown(shapes, place) { shape ->
        val color = shape.color?.let(pen::markOf) ?: Color.Transparent
        if (shape.isArea) drawPath(shape.path, color, alpha = shape.opacity)
        drawPath(shape.path, color, style = Stroke(shape.lineWidth.dp.toPx() / place.view.scale))
    }
}

private fun DrawScope.drawShown(
    shapes: List<MapShape>,
    place: PlanePlace,
    draw: DrawScope.(MapShape) -> Unit,
) {
    val visible = place.visible
    onPlane(place) { shapes.forEach { if (it.bounds.overlaps(visible)) draw(it) } }
}
