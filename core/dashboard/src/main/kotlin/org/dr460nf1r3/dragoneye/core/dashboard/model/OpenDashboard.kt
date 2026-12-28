package org.dr460nf1r3.dragoneye.core.dashboard.model

public sealed interface OpenDashboard {
    public data class Live(
        val dashboard: Dashboard,
    ) : OpenDashboard

    /** The last results that the phone kept. */
    public data class Snapshot(
        val snapshot: DashboardSnapshot,
    ) : OpenDashboard
}
