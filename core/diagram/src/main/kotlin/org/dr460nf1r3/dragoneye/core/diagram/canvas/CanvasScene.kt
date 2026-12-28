package org.dr460nf1r3.dragoneye.core.diagram.canvas

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramScene
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneScales
import org.dr460nf1r3.dragoneye.core.diagram.plane.boundsOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.unionOf

private const val MARGIN = 4f

/** A canvas has the pixels of the browser, and one of them is at most one dp before a zoom. */
@Stable
internal class CanvasScene(
    val elements: List<DrawnElement>,
    val lines: List<DrawnLine>,
    frame: DrawnElement?,
) : DiagramScene {
    private val layers = listOfNotNull(frame) + elements

    /** What is behind each element. A text needs a colour that is readable there. */
    val grounds = layers.map { drawn -> if (drawn.isOpaque) drawn else behind(drawn) }

    override val items = elements.map { it.item }
    override val byId = items.associateBy(PlaneItem::id)
    override val listed: List<PlaneItem> =
        elements.mapNotNull { drawn -> drawn.item.takeIf { drawn.isTold } }.ifEmpty { items }
    override val scales = PlaneScales(largestFit = 1f, largest = 6f)
    override val bounds =
        unionOf(layers.map { it.space } + lines.map { it.space }).inflate(MARGIN)

    override fun DrawScope.draw(
        place: PlanePlace,
        selected: String?,
        pen: PlanePen,
    ) {
        layers.zip(grounds).filter { (drawn, _) -> drawn.space.overlaps(place.visible) }.forEach { (drawn, below) ->
            rotate(drawn.element.place.rotation, pivot = place.toScreen(drawn.rect.center)) {
                drawElement(drawn = drawn, ground = groundOf(below, pen.colors), place = place, pen = pen)
            }
        }
        lines.filter { it.space.overlaps(place.visible) }.forEach { drawLine(it, place, pen) }
        elements.find { it.item.id == selected }?.let { drawn ->
            rotate(drawn.element.place.rotation, pivot = place.toScreen(drawn.rect.center)) {
                drawSelection(drawn.rect.shownOn(place), pen.colors.selection)
            }
        }
    }

    // The last element with an area behind the middle of this one.
    private fun behind(drawn: DrawnElement): DrawnElement? =
        layers.takeWhile { it !== drawn }.lastOrNull { it.isOpaque && it.space.contains(drawn.space.center) }
}

internal fun groundOf(
    below: DrawnElement?,
    colors: MarkColors,
) = Ground(
    color = below?.fill?.takeIf { below.image == null }?.let(colors::areaOf) ?: colors.surface,
    isImage = below?.image != null,
)

internal fun Rect.shownOn(place: PlanePlace): Rect =
    Rect(topLeft = place.toScreen(topLeft), bottomRight = place.toScreen(bottomRight))

internal val DrawnLine.space: Rect get() = boundsOf(points).inflate(width * ARROW_LENGTH)
