package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The panels of a dashboard and the [view] with the variables that they have. */
public data class PanelList(
    val view: DashboardView,
    val panels: List<ListedPanel>,
)
