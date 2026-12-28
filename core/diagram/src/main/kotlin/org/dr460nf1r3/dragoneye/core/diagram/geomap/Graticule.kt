package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.dashboard.geo.GeoPoint
import org.dr460nf1r3.dragoneye.core.dashboard.geo.Mercator
import org.dr460nf1r3.dragoneye.core.diagram.canvas.shownOn
import org.dr460nf1r3.dragoneye.core.diagram.plane.Kept
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import kotlin.math.ceil
import kotlin.math.floor

private const val FULL_TURN = 360.0
private const val LAST_LATITUDE = 80.0
private const val PARTS = 1_000.0
private const val LABEL = 10f
private const val PLATE = 0.7f
private const val KEPT_TEXTS = 64
private val DISTANCE = 72.dp
private val LABEL_GAP = 4.dp

// Each step is a multiple of the ones after the next one, so most lines stay during a zoom.
private val STEPS =
    listOf(90.0, 45.0, 30.0, 15.0, 10.0, 5.0, 2.0, 1.0, 0.5, 0.2, 0.1, 0.05, 0.02, 0.01, 0.005, 0.002, 0.001)

/** The degrees between two lines that are at least the [least] distance apart. The [scale] is the size of one unit. */
internal fun graticuleStep(
    scale: Float,
    least: Float,
): Double = STEPS.last { it == STEPS.first() || it / FULL_TURN * WORLD * scale >= least }

/** Calls [draw] for the multiples of the [step] in the [visible] degrees. */
internal inline fun forEachDegree(
    visible: ClosedFloatingPointRange<Double>,
    step: Double,
    draw: (Double) -> Unit,
) {
    val first = ceil(visible.start / step - 1 / PARTS).toInt()
    val last = floor(visible.endInclusive / step + 1 / PARTS).toInt()
    for (line in first..last) draw(Math.round(line * step * PARTS) / PARTS)
}

/** Lines of longitude and latitude with their degrees at the edges, because a base without tiles has few landmarks. */
internal class Graticule(
    texts: Coordinates,
) {
    private val longitudes = Kept<Double, String>(KEPT_TEXTS) { texts.longitude(it) }
    private val latitudes = Kept<Double, String>(KEPT_TEXTS) { texts.latitude(it) }

    fun DrawScope.draw(
        place: PlanePlace,
        pen: PlanePen,
    ) {
        val step = graticuleStep(scale = place.view.scale, least = DISTANCE.toPx())
        val visible = place.visible.intersect(WHOLE)
        val space = visible.shownOn(place)
        val east = degreesOf(visible.left)..degreesOf(visible.right)
        val lowest = maxOf(a = latitudeOf(visible.bottom), b = -LAST_LATITUDE)
        val north = lowest..minOf(a = latitudeOf(visible.top), b = LAST_LATITUDE)
        val color = pen.colors.quietLine
        forEachDegree(east, step) { degrees ->
            val x = place.xOf(degrees)
            drawLine(color, start = Offset(x = x, y = space.top), end = Offset(x = x, y = space.bottom))
        }
        forEachDegree(north, step) { degrees ->
            val y = place.yOf(degrees)
            drawLine(color, start = Offset(x = space.left, y = y), end = Offset(x = space.right, y = y))
        }
        val gap = LABEL_GAP.toPx()
        var highest = 0
        forEachDegree(east, step) { degrees ->
            val label = pen.steady(longitudes[degrees], LABEL)
            val x = place.xOf(degrees) + gap
            highest = maxOf(a = highest, b = label.size.height)
            if (x + label.size.width < space.right) {
                drawLabel(label, at = Offset(x = x, y = space.bottom - label.size.height), pen)
            }
        }
        forEachDegree(north, step) { degrees ->
            val label = pen.steady(latitudes[degrees], LABEL)
            val y = place.yOf(degrees)
            if (y - label.size.height - gap > space.top && y < space.bottom - highest - gap) {
                drawLabel(label, at = Offset(x = space.left + gap, y = y - label.size.height), pen)
            }
        }
    }

    private fun DrawScope.drawLabel(
        label: TextLayoutResult,
        at: Offset,
        pen: PlanePen,
    ) {
        drawRect(color = pen.colors.surface, topLeft = at, size = label.size.toSize(), alpha = PLATE)
        drawText(label, pen.colors.quietText, topLeft = at)
    }

    private fun PlanePlace.xOf(longitude: Double) =
        toScreen(GeoPoint(longitude = longitude, latitude = 0.0).onPlane()).x

    private fun PlanePlace.yOf(latitude: Double) = toScreen(GeoPoint(longitude = 0.0, latitude = latitude).onPlane()).y

    private fun degreesOf(x: Float): Double = (x / WORLD - 1.0 / 2) * FULL_TURN

    private fun latitudeOf(y: Float): Double = Mercator.latitudeOf(y / WORLD.toDouble())
}
