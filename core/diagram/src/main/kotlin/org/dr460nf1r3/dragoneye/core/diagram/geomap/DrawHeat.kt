package org.dr460nf1r3.dragoneye.core.diagram.geomap

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val CELLS = 5
private const val COLORS = 64
private const val SOLID = 0.5f
private const val MOST_OPACITY = 0.85f
private val SMALLEST_CELL = 1.dp

/** The colours lie over the map, so a cold place becomes transparent. */
internal fun DrawScope.drawHeat(
    heat: MapPart.Heat,
    place: PlanePlace,
    pen: PlanePen,
) {
    val reach = (heat.radius + heat.blur).dp.toPx()
    val cell = (reach / CELLS).coerceAtLeast(SMALLEST_CELL.toPx()).roundToInt().coerceAtLeast(1)
    val corner = place.toScreen(Offset.Zero)
    val shift = Offset(x = corner.x.mod(cell.toFloat()) - cell, y = corner.y.mod(cell.toFloat()) - cell)
    val grid =
        HeatGrid(
            columns = ceil(size.width / cell).toInt() + 2,
            rows = ceil(size.height / cell).toInt() + 2,
            reach = reach / cell,
        )
    val far = place.visible.inflate(reach / place.view.scale)
    heat.points.forEachIndexed { index, point ->
        if (far.contains(point)) grid.add((place.toScreen(point) - shift) / cell.toFloat(), heat.weights[index])
    }
    grid.spread(blur = heat.blur.dp.toPx() / cell)
    val colors =
        IntArray(COLORS + 1) { step ->
            val share = step / COLORS.toFloat()
            val alpha = (share / SOLID).coerceAtMost(1f) * MOST_OPACITY
            pen.colors
                .areaOf(heat.ramp, share)
                .copy(alpha = alpha)
                .toArgb()
        }
    val pixels = IntArray(grid.warmth.size) { colors[(grid.warmth[it] * COLORS).roundToInt()] }
    val image = Bitmap.createBitmap(pixels, grid.columns, grid.rows, Bitmap.Config.ARGB_8888).asImageBitmap()
    drawImage(
        image = image,
        dstOffset = IntOffset(x = shift.x.roundToInt(), y = shift.y.roundToInt()),
        dstSize = IntSize(width = grid.columns * cell, height = grid.rows * cell),
        filterQuality = FilterQuality.Low,
    )
}
