package org.dr460nf1r3.dragoneye.core.chart.plot

/** The [chart] is null if the result of the queries has nothing for it. */
internal data class PlotResult<out T : Any>(
    val chart: T?,
)
