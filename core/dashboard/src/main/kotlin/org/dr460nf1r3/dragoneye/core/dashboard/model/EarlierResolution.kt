package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The result from before the last change of the user, and the choices that it is for. */
public data class EarlierResolution(
    val resolved: ResolvedDashboard,
    val selection: VariableSelection,
    val window: TimeWindow,
    /** True if the dashboard only loads its data again. A time such as `now-1h` then has another meaning. */
    val isRefresh: Boolean = false,
)
