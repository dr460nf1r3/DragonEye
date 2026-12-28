package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.thinned

/** The [model] for a [window] of its axis, with only the samples that change the picture. */
internal fun TimeSeriesModel.seenIn(window: LongRange): TimeSeriesModel {
    val seen = series.map { it.copy(extents = it.extents.thinned(window)) }
    return TimeSeriesModel(
        series = seen,
        axes = seen.groupBy { it.axis }.map { (key, members) -> ChartAxis(key, members) },
        window = window,
    )
}

internal val TimeSeriesModel.values: Int get() = series.sumOf { it.samples.size }
