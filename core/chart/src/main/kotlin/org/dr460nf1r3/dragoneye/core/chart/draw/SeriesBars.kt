package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.math.PlotPoint
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale

private const val BAR_SHARE = 0.6f
private const val MIN_BAR_WIDTH = 1f

/** Ported from src/paths/bars.js of uPlot 1.6.32 (MIT), with the bar width of Grafana. */
internal fun barsOf(
    points: List<PlotPoint>,
    frame: PlotFrame,
    scale: ValueScale,
    sizes: ShapeSizes,
): List<Rect> {
    val centers = points.map { frame.xOf(it.time) }
    val distance = centers.zipWithNext { left, right -> right - left }.filter { it > 0 }.minOrNull() ?: frame.area.width
    val half = (distance * BAR_SHARE).coerceIn(minimumValue = MIN_BAR_WIDTH, maximumValue = sizes.maxBarWidth) / 2
    return points.zip(centers) { point, center ->
        val top = frame.yOf(point.top, scale)
        val base = frame.startOf(point.base, scale)
        Rect(
            left = center - half,
            top = minOf(a = top, b = base),
            right = center + half,
            bottom = maxOf(a = top, b = base),
        )
    }
}
