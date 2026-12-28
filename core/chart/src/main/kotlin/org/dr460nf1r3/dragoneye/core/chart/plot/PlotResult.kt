package org.dr460nf1r3.dragoneye.core.chart.plot

import org.dr460nf1r3.dragoneye.core.chart.panel.LegendItem
import org.dr460nf1r3.dragoneye.core.chart.panel.StableList

/** The [chart] is null if the result of the queries has nothing for it. */
internal data class PlotResult<out T : Any>(
    val chart: T?,
    val legend: StableList<LegendItem>,
)
