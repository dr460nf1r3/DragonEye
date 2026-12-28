package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.chart.data.ChartSeries
import org.dr460nf1r3.dragoneye.core.chart.data.HistogramBuckets
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale

/**
 * A bar fills its bucket except for the [gap]. An empty bucket has none.
 * Ported from src/paths/bars.js of uPlot 1.6.32 (MIT), with the size of a bucket.
 */
internal fun bucketBars(
    series: ChartSeries,
    buckets: HistogramBuckets,
    frame: PlotFrame,
    scale: ValueScale,
    gap: Float,
): List<Rect> =
    series.extents.mapNotNull { (start, extent) ->
        val sides = buckets.indexAt(start)?.let { frame.visibleSidesOf(start..buckets.ends[it], gap) }
        if (sides == null || extent == null || extent.top == extent.base) {
            null
        } else {
            Rect(
                left = sides.start,
                top = frame.yOf(extent.top, scale),
                right = sides.endInclusive,
                bottom = frame.yOf(extent.base, scale),
            )
        }
    }

/** The visible part between two places, or null if there is none. */
internal fun PlotFrame.visibleSidesOf(
    places: LongRange,
    gap: Float,
): ClosedFloatingPointRange<Float>? {
    val left = xOf(places.first)
    val right = xOf(places.last)
    val inset = minOf(a = gap, b = (right - left) / GAP_SHARE) / 2
    val visible = maxOf(a = left + inset, b = area.left)..minOf(a = right - inset, b = area.right)
    return visible.takeIf { it.start < it.endInclusive }
}

// A thin bar keeps most of its width.
private const val GAP_SHARE = 4
