package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace

private val LEAST_LINE = 1.dp

/** Draws in units of the plane. */
internal fun DrawScope.drawLine(
    look: LineLook,
    place: PlanePlace,
    pen: PlanePen,
) {
    val paths = look.pathsFor(width = look.line.width.coerceAtLeast(LEAST_LINE.toPx() / place.view.scale))
    val color = look.line.color?.let(pen::markOf) ?: pen.colors.text
    drawPath(paths.body, color, style = Stroke(width = paths.width, pathEffect = look.dashes))
    paths.arrows.forEach { drawPath(it, color) }
}
