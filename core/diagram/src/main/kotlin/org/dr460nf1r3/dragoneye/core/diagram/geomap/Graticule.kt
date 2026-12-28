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
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

private const val FULL_TURN = 360.0
private const val LAST_LATITUDE = 80.0
private const val PARTS = 1_000.0
private const val LABEL = 10f
private const val PLATE = 0.7f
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

/** The multiples of the [step] in the [visible] degrees. */
internal fun graticuleLines(
    visible: ClosedFloatingPointRange<Double>,
    step: Double,
): List<Double> {
    val first = ceil(visible.start / step - 1 / PARTS).toInt()
    val last = floor(visible.endInclusive / step + 1 / PARTS).toInt()
    return (first..last).map { Math.round(it * step * PARTS) / PARTS }
}

/** Lines of longitude and latitude with their degrees at the edges, because a base without tiles has few landmarks. */
internal fun DrawScope.drawGraticule(
    texts: Coordinates,
    place: PlanePlace,
    pen: PlanePen,
) {
    val step = graticuleStep(scale = place.view.scale, least = DISTANCE.toPx())
    val visible = place.visible.intersect(WHOLE)
    val space = visible.shownOn(place = place)
    val gap = LABEL_GAP.toPx()
    val color = pen.colors.quietLine
    val east = degreesOf(visible.left)..degreesOf(visible.right)
    val north =
        Mercator.latitudeOf(visible.bottom / WORLD.toDouble())..Mercator.latitudeOf(visible.top / WORLD.toDouble())
    val meridians =
        graticuleLines(east, step).map { degrees ->
            val x = place.toScreen(GeoPoint(longitude = degrees, latitude = 0.0).onPlane()).x
            drawLine(color, start = Offset(x = x, y = space.top), end = Offset(x = x, y = space.bottom))
            x to with(pen) { steady(texts.longitude(degrees), LABEL) }
        }
    val parallels =
        graticuleLines(north, step).filter { abs(it) <= LAST_LATITUDE }.map { degrees ->
            val y = place.toScreen(GeoPoint(longitude = 0.0, latitude = degrees).onPlane()).y
            drawLine(color, start = Offset(x = space.left, y = y), end = Offset(x = space.right, y = y))
            y to with(pen) { steady(texts.latitude(degrees), LABEL) }
        }
    val below = meridians.maxOfOrNull { (_, label) -> label.size.height } ?: 0
    parallels
        .filter { (y, label) -> y - label.size.height - gap > space.top && y < space.bottom - below - gap }
        .forEach { (y, label) ->
            drawLabel(label, at = Offset(x = space.left + gap, y = y - label.size.height), pen)
        }
    meridians.filter { (x, label) -> x + gap + label.size.width < space.right }.forEach { (x, label) ->
        drawLabel(label, at = Offset(x = x + gap, y = space.bottom - label.size.height), pen)
    }
}

private fun degreesOf(x: Float): Double = (x / WORLD - 1.0 / 2) * FULL_TURN

private fun DrawScope.drawLabel(
    label: TextLayoutResult,
    at: Offset,
    pen: PlanePen,
) {
    drawRect(color = pen.colors.surface, topLeft = at, size = label.size.toSize(), alpha = PLATE)
    drawText(label, pen.colors.quietText, topLeft = at)
}
