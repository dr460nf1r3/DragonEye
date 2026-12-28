package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.HeatmapModel
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import kotlin.math.roundToInt

private val LABEL_GAP = 6.dp

/** The labels of both axes, with a line behind the cells for each bucket that has one. */
internal fun DrawScope.drawHeatmapAxes(
    layout: HeatmapLayout,
    colors: ChartColors,
) {
    val area = layout.frame.area
    val gap = LABEL_GAP.toPx()
    layout.ticks.forEach { (y, label) ->
        drawGridLine(y, layout.frame, colors)
        val x = if (layout.isRight) area.right + gap else area.left - gap - label.size.width
        drawText(label, colors.quietText, Offset(x = x, y = y - label.size.height / 2))
    }
    layout.timeLabels.forEach { (middle, label) ->
        drawText(label, colors.quietText, Offset(x = middle - label.size.width / 2, y = area.bottom + gap))
    }
}

/** Stretches each column of the [raster] to its time. */
internal fun DrawScope.drawHeatmapCells(
    model: HeatmapModel,
    raster: ImageBitmap,
    frame: PlotFrame,
    gap: Float,
) {
    model.columns.forEachIndexed { index, column ->
        frame.visibleSidesOf(column.time, gap)?.let { sides ->
            val left = sides.start.roundToInt()
            val width = (sides.endInclusive.roundToInt() - left).coerceAtLeast(1)
            drawImage(
                image = raster,
                srcOffset = IntOffset(x = index, y = 0),
                srcSize = IntSize(width = 1, height = raster.height),
                dstOffset = IntOffset(x = left, y = frame.area.top.roundToInt()),
                dstSize = IntSize(width = width, height = frame.area.height.roundToInt()),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

/** The visible part of the cell at the cursor, or null if there is none. */
internal fun HeatmapModel.areaAt(
    time: Long,
    place: Float?,
    frame: PlotFrame,
): Rect? {
    val sides = columnAt(time)?.let { frame.visibleSidesOf(it.time, gap = 0f) }
    val places = cellAt(time, place)?.let(::placesOf)
    return if (sides == null || places == null) {
        null
    } else {
        Rect(
            left = sides.start,
            top = frame.heightOf(places.endInclusive),
            right = sides.endInclusive,
            bottom = frame.heightOf(places.start),
        )
    }
}

private fun PlotFrame.heightOf(place: Double): Float = area.bottom - place.coerceIn(0.0..1.0).toFloat() * area.height
