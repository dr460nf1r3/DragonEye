package org.dr460nf1r3.dragoneye.core.chart.panel

import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions.Calculation

/** One line of the legend. The [isFilled] mark of a state is a block and not a line. */
internal data class LegendItem(
    val name: String,
    val color: ChartColor,
    val values: Map<Calculation, String> = emptyMap(),
    val isFilled: Boolean = false,
)
