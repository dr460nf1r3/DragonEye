package org.dr460nf1r3.dragoneye.core.chart.math

/** One series that is stacked. Only series with the same [group] are on top of each other, and null is no group. */
internal data class StackedSeries(
    val samples: List<TimedValue<Double>>,
    val group: Any?,
)
