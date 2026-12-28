package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramScene
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneImage
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneScales
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneStart

private const val LARGEST_ZOOM = 14
private const val LARGEST_FIT = 8f

/** The world on a plane. The [land] is below the [parts]. */
@Stable
internal class MapScene(
    val land: List<MapShape>,
    val parts: List<MapPart>,
    override val items: List<PlaneItem>,
    override val start: PlaneStart?,
    coordinates: Coordinates,
) : DiagramScene {
    override val byId = items.associateBy(PlaneItem::id)
    override val bounds = WHOLE
    override val scales = PlaneScales(largestFit = LARGEST_FIT, largest = scaleOf(LARGEST_ZOOM.toDouble()))

    private val heats = parts.filterIsInstance<MapPart.Heat>()
    override val hasImages: Boolean = heats.isNotEmpty()

    private val graticule = Graticule(coordinates)

    override fun imagesAt(
        place: PlanePlace,
        colors: MarkColors,
    ): List<PlaneImage> = heats.map { it.imageAt(place, colors) }

    override fun DrawScope.draw(
        place: PlanePlace,
        selected: String?,
        pen: PlanePen,
    ) {
        drawLand(land, place, pen)
        with(graticule) { draw(place, pen) }
        parts.forEach { part ->
            when (part) {
                is MapPart.Shapes -> drawShapes(part.shapes, place, pen)
                is MapPart.Tracks -> drawTracks(part.tracks, place, pen)
                is MapPart.Marks -> drawMarks(part.shown, place, pen)
                is MapPart.Heat -> pen.images.getOrNull(heats.indexOfFirst { it === part })?.run { draw(place) }
            }
        }
        byId[selected]?.let { drawChosen(it.area, place, pen) }
    }
}
