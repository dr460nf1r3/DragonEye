package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** The only entry point of the dashboard engine for a screen. */
public interface DashboardViewer {
    /** Gives the snapshot of the dashboard at once if there is one, and then the answer of the server. */
    public fun open(
        profile: Profile,
        uid: String,
    ): Flow<FeedReading<OpenDashboard>>

    /**
     * Runs the queries of the variables. Call it again when the selection or the window changes. With the [earlier]
     * resolution of the same [dashboard], it only runs the queries that the change has an effect on.
     */
    public suspend fun resolve(
        profile: Profile,
        dashboard: Dashboard,
        selection: VariableSelection,
        window: TimeWindow,
        earlier: EarlierResolution? = null,
    ): Outcome<ResolvedDashboard>

    /**
     * Gives the same as [resolve] in steps, so a panel only waits for the variables that it uses. The last value is
     * complete. A step before it can be the earlier resolution of another call.
     */
    public fun resolutions(
        profile: Profile,
        dashboard: Dashboard,
        selection: VariableSelection,
        window: TimeWindow,
        earlier: EarlierResolution? = null,
    ): Flow<Outcome<ResolvedDashboard>>

    /** Queries the visible panels and repeats this at each refresh. The flow ends only without a refresh interval. */
    public fun panels(view: DashboardView): Flow<Map<PanelKey, PanelState>>

    /** The panels that ask the same in both views, so an answer of the [earlier] one is also right in the [view]. */
    public suspend fun samePanels(
        view: DashboardView,
        earlier: DashboardView,
    ): Set<PanelKey>

    /** What the charts show next to their data. It repeats at each refresh, as [panels] does. */
    public fun events(request: EventRequest): Flow<DashboardEvents>

    /** The queries of the [panel] for the query console, for the Prometheus of the profile or for a Loki. */
    public suspend fun expressions(
        view: DashboardView,
        panel: PanelKey,
    ): List<PanelExpression>

    /** The links of the [panel] with the values of the [view]. Null if there is no such panel. */
    public suspend fun links(
        view: DashboardView,
        panel: PanelKey,
    ): PanelLinks?

    /** Empty if the [panel] has no log lines and no query for the Prometheus of a profile that also has Loki. */
    public suspend fun logs(
        view: DashboardView,
        panel: PanelKey,
    ): List<PanelLogs>
}
