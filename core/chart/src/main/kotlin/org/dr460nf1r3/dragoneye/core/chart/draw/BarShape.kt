package org.dr460nf1r3.dragoneye.core.chart.draw

import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.GaugeRange
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode

internal data class BarShape(
    val color: ChartColor,
    val ranges: List<GaugeRange>,
    val mode: DisplayMode,
    val isVertical: Boolean,
    val hasTrack: Boolean = true,
)
