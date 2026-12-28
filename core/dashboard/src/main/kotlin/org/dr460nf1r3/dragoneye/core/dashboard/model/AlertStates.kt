package org.dr460nf1r3.dragoneye.core.dashboard.model

public data class AlertStates(
    val byPanel: Map<PanelKey, List<ChartEvent.AlertState>>,
    /** True if the server has more series than the app reads. */
    val isIncomplete: Boolean,
)
