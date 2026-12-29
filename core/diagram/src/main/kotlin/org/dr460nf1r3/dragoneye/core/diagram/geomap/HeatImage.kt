package org.dr460nf1r3.dragoneye.core.diagram.geomap

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColors
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneImage
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val CELLS = 5
private const val COLORS = 64
private const val SOLID = 0.5f
private const val MOST_OPACITY = 0.85f

// A pan shows this share of the window beside it before the next image is ready.
private const val BESIDE = 0.25f

/** The colours lie over the map, so a cold place becomes transparent. */
internal fun MapPart.Heat.imageAt(
    place: PlanePlace,
    colors: MarkColors,
): PlaneImage {
    val reach = (radius + blur) * place.density
    val cell = (reach / CELLS).coerceAtLeast(place.density).roundToInt().coerceAtLeast(1)
    val space = place.window.size * (1 + 2 * BESIDE)
    val corner = cornerOf(place, cell.toFloat())
    val grid =
        HeatGrid(
            columns = ceil(space.width / cell).toInt() + 2,
            rows = ceil(space.height / cell).toInt() + 2,
            reach = reach / cell,
        )
    val end = corner + Offset(x = grid.columns * cell.toFloat(), y = grid.rows * cell.toFloat())
    val area = Rect(topLeft = place.toPlane(corner), bottomRight = place.toPlane(end))
    val far = area.inflate(reach / place.view.scale)
    points.forEachIndexed { index, point ->
        if (far.contains(point)) grid.add((place.toScreen(point) - corner) / cell.toFloat(), weights[index])
    }
    grid.spread(blur = blur * place.density / cell)
    val steps = stepsOf(colors)
    val pixels = IntArray(grid.warmth.size) { steps[(grid.warmth[it] * COLORS).roundToInt()] }
    val image = Bitmap.createBitmap(pixels, grid.columns, grid.rows, Bitmap.Config.ARGB_8888)
    return PlaneImage(area, image.asImageBitmap())
}

// The cells stay at their places of the map, so a pan does not change their colours.
private fun cornerOf(
    place: PlanePlace,
    cell: Float,
): Offset {
    val first = Offset(x = place.window.size.width, y = place.window.size.height) * -BESIDE
    val origin = place.toScreen(Offset.Zero) - first
    return first + Offset(x = origin.x.mod(cell) - cell, y = origin.y.mod(cell) - cell)
}

private fun MapPart.Heat.stepsOf(colors: MarkColors): IntArray =
    IntArray(COLORS + 1) { step ->
        val share = step / COLORS.toFloat()
        val alpha = (share / SOLID).coerceAtMost(1f) * MOST_OPACITY
        colors.areaOf(ramp, share).copy(alpha = alpha).toArgb()
    }
