package org.dr460nf1r3.dragoneye.core.dashboard.model

public data class DashboardEvents(
    val byPanel: Map<PanelKey, List<ChartEvent>> = emptyMap(),
    val notices: List<EventNotice> = emptyList(),
) {
    /** True if a query gave no answer, so there can be events that are not here. */
    val hasFailure: Boolean get() = notices.any { it is EventNotice.Failed || it is EventNotice.AlertsFailed }
}
