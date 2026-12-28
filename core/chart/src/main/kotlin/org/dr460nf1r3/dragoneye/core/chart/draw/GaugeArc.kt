package org.dr460nf1r3.dragoneye.core.chart.draw

import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.GaugeRange
import org.dr460nf1r3.dragoneye.core.dashboard.model.GaugeBar

/** What a gauge shows around its value. The [neutral] share is the place where the bar starts, from 0 to 1. */
internal data class GaugeArc(
    val color: ChartColor,
    val ranges: List<GaugeRange>,
    val hasRanges: Boolean,
    val hasLabels: Boolean,
    val isCircle: Boolean = false,
    val bar: GaugeBar = GaugeBar(),
    val neutral: Float = 0f,
)
