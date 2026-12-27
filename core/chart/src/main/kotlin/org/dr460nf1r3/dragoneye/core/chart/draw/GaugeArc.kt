package org.dr460nf1r3.dragoneye.core.chart.draw

import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.GaugeRange

/** What a gauge shows around its value. */
internal data class GaugeArc(
    val color: ChartColor,
    val ranges: List<GaugeRange>,
    val hasRanges: Boolean,
    val hasLabels: Boolean,
)
