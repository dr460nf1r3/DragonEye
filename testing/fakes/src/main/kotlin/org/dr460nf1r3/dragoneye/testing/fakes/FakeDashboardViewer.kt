package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The test sets what the engine gives. The variables have no options unless the test sets [resolution]. */
class FakeDashboardViewer(
    var opened: Outcome<OpenDashboard> = Outcome.Failure(StackError.NotFound),
) : DashboardViewer {
    var resolution: (Dashboard, VariableSelection) -> Outcome<ResolvedDashboard> = { dashboard, _ ->
        Outcome.Success(ResolvedDashboard(dashboard, variables = emptyList(), rows = dashboard.rows))
    }
    val panelStates = MutableStateFlow(emptyMap<PanelKey, PanelState>())

    /** The queries of each panel. They get the window of the view. */
    var queries = emptyList<PanelExpression>()

    /** The links of each panel. */
    var panelLinks = emptyList<ResolvedLink>()

    /** The links of each point. */
    var pointLinks = emptyList<ResolvedLink>()
    val points = mutableListOf<DataPoint>()

    /** The steps before the result of [resolution]. */
    var steps: Flow<ResolvedDashboard> = emptyFlow()

    val earlierResolutions = mutableListOf<EarlierResolution?>()
    val windows = mutableListOf<TimeWindow>()
    val views = mutableListOf<DashboardView>()

    override suspend fun open(
        profile: Profile,
        uid: String,
    ): Outcome<OpenDashboard> = opened

    override suspend fun resolve(
        profile: Profile,
        dashboard: Dashboard,
        selection: VariableSelection,
        window: TimeWindow,
        earlier: EarlierResolution?,
    ): Outcome<ResolvedDashboard> {
        earlierResolutions += earlier
        windows += window
        return resolution(dashboard, selection)
    }

    override fun resolutions(
        profile: Profile,
        dashboard: Dashboard,
        selection: VariableSelection,
        window: TimeWindow,
        earlier: EarlierResolution?,
    ): Flow<Outcome<ResolvedDashboard>> =
        flow {
            steps.collect { emit(Outcome.Success(it)) }
            emit(
                resolve(
                    profile = profile,
                    dashboard = dashboard,
                    selection = selection,
                    window = window,
                    earlier = earlier,
                ),
            )
        }

    override fun panels(view: DashboardView): Flow<Map<PanelKey, PanelState>> {
        views += view
        return panelStates
    }

    override suspend fun expressions(
        view: DashboardView,
        panel: PanelKey,
    ): List<PanelExpression> = queries.map { it.copy(window = view.window) }

    override suspend fun links(
        view: DashboardView,
        panel: PanelKey,
        point: DataPoint?,
    ): List<ResolvedLink> {
        if (point == null) return panelLinks
        points += point
        return pointLinks
    }
}
