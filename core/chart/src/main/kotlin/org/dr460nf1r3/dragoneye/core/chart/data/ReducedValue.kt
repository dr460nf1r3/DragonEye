package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.format.DisplayText
import org.dr460nf1r3.dragoneye.core.chart.math.TimedValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint

/** One value of a stat, a gauge or a bar gauge. The [samples] are the series that it stands for. */
internal data class ReducedValue(
    val name: String,
    val display: DisplayText,
    val color: ChartColor,
    val field: PanelField,
    val samples: List<TimedValue<Double>>,
    /** Null without links. */
    val point: DataPoint?,
)
