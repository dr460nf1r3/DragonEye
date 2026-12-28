package org.dr460nf1r3.dragoneye.core.chart.draw

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapCell
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel

private const val MAX_PIXELS = 4_000_000

// A low cell keeps most of its height.
private const val GAP_SHARE = 4

/**
 * An image with one pixel of width for each column. A zoom of the time stretches it, so the cells are drawn only once.
 * The [height] is the one of the plot, because native buckets have different heights.
 */
internal fun heatmapRaster(
    model: HeatmapModel,
    palette: List<Color>,
    height: Int,
    gap: Float,
): ImageBitmap {
    val width = model.columns.size
    val rows = height.coerceIn(1..maxOf(a = MAX_PIXELS / width, b = 1))
    val pixels = heatmapPixels(model = model, palette = palette, height = rows, gap = gap)
    return Bitmap.createBitmap(pixels, width, rows, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * The colours of the image from the top to the bottom. A cell that is not shown stays transparent.
 * Ported from public/app/plugins/panel/heatmap/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun heatmapPixels(
    model: HeatmapModel,
    palette: List<Color>,
    height: Int,
    gap: Float,
): IntArray {
    val width = model.columns.size
    val colors = palette.map(Color::toArgb)
    val pixels = IntArray(width * height)
    model.columns.forEachIndexed { index, column ->
        column.cells.filter(model::isShown).forEach { cell ->
            val color = colors[model.stepOf(cell, colors.size)]
            model.rowsOf(cell, height, gap).forEach { row -> pixels[row * width + index] = color }
        }
    }
    return pixels
}

// A cell has at least one pixel, unless it is outside of the axis.
private fun HeatmapModel.rowsOf(
    cell: HeatmapCell,
    height: Int,
    gap: Float,
): IntRange {
    val places = placesOf(cell)
    return if (places == null || places.endInclusive <= 0 || places.start >= 1) {
        IntRange.EMPTY
    } else {
        val top = (1 - places.endInclusive) * height
        val bottom = (1 - places.start) * height
        val inset = minOf(a = gap.toDouble(), b = (bottom - top) / GAP_SHARE) / 2
        val first = Math.round(top + inset).coerceIn(minimumValue = 0, maximumValue = height - 1L).toInt()
        val last = Math.round(bottom - inset).toInt() - 1
        first..last.coerceIn(first..<height)
    }
}
