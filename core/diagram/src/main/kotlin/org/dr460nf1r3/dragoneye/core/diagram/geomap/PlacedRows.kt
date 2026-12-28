package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.diagram.card.uniqueIds
import org.dr460nf1r3.dragoneye.core.diagram.dimension.firstWithTexts
import org.dr460nf1r3.dragoneye.core.diagram.dimension.plainAt
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem

// Each row costs about a kilobyte, and nobody can tell so many markers from each other.
private const val MOST_PLACES = 20_000

/** The first rows of a [frame] that have a place. The [index] is the one of the layer. */
internal class PlacedRows(
    private val index: Int,
    private val frame: ShownFrame,
    points: List<GeoPoint?>,
    private val coordinates: Coordinates,
) {
    private val names = frame.firstWithTexts
    val rows: List<Pair<Int, GeoPoint>> =
        points
            .asSequence()
            .mapIndexedNotNull { row, point -> point?.let { row to it } }
            .take(MOST_PLACES)
            .toList()

    /** The number of rows with a place, which can be more than the map draws. */
    val all: Int = points.count { it != null }

    /** The rows that have no place. */
    val gaps: Int = points.size - all

    val places: List<Offset> get() = rows.map { it.second.onPlane() }

    /** As in Grafana, equal markers at one place are one marker. */
    fun marks(
        values: StyleValues,
        look: MapMark.Look,
    ): List<MapMark> {
        val marks =
            rows.mapTo(linkedSetOf()) { (row, point) ->
                MapMark(
                    at = point.onPlane(),
                    radius = values.sizeAt(row),
                    color = values.colorAt(row),
                    look = look,
                    rotation = values.rotationAt(row),
                    text = values.textAt(row),
                )
            }
        return marks.toList()
    }

    /** What a touch on the rows shows. The [radius] is in dp. */
    fun items(radius: (row: Int) -> Float): List<PlaneItem> {
        val titles = rows.map { (row, point) -> names.plainAt(row).ifEmpty { coordinates.textOf(point) } }
        val ids = uniqueIds(titles)
        return rows.mapIndexed { place, (row, point) ->
            PlaneItem(
                id = "$index:${ids[place]}",
                title = titles[place],
                facts = LateFacts(frame.fields, row),
                area = PlaneArea.Mark(center = point.onPlane(), radius = radius(row)),
            )
        }
    }
}
