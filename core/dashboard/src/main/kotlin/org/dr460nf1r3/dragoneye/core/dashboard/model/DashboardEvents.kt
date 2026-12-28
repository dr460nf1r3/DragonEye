package org.dr460nf1r3.dragoneye.core.dashboard.model

public data class DashboardEvents(
    val byPanel: Map<PanelKey, List<ChartEvent>> = emptyMap(),
    val notices: List<EventNotice> = emptyList(),
)
