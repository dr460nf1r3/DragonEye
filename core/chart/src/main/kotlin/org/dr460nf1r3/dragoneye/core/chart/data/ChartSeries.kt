package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue

/** One series of a time series panel. The [samples] have the values, and the [extents] have the places on the plot. */
internal data class ChartSeries(
    val field: PanelField,
    val color: ChartColor,
    val style: SeriesStyle,
    val axis: AxisKey,
    val samples: List<TimedValue<Double>>,
    val extents: List<TimedValue<Extent>>,
    /** The chart draws the values as a part of its own marks, and the series only gives its axis their range. */
    val isMark: Boolean = false,
)
