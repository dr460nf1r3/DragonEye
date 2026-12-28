package org.dr460nf1r3.dragoneye.core.chart.data

import org.dr460nf1r3.dragoneye.core.chart.math.StateSpan

internal data class TimelineRow(
    val field: PanelField,
    val spans: List<StateSpan<TimelineState>>,
)
