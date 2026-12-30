package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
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
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRefusal
import java.time.Instant
import kotlin.time.Duration

/** The test sets what the engine gives. The variables have no options unless the test sets [resolution]. */
class FakeDashboardViewer(
    var opened: Outcome<OpenDashboard> = Outcome.Failure(StackError.NotFound),
) : DashboardViewer {
    var resolution: (Dashboard, VariableSelection) -> Outcome<ResolvedDashboard> = { dashboard, _ ->
        Outcome.Success(ResolvedDashboard(dashboard, variables = emptyList(), rows = dashboard.rows))
    }

    /** The states in it at the start of a view are answers from before, and the view asks for all of them again. */
    val panelStates = MutableStateFlow(emptyMap<PanelKey, PanelState>())

    /** The queries of each panel. They get the window of the view. */
    var queries = emptyList<PanelExpression>()

    /** The links of each panel for one view. */
    var links: (DashboardView) -> PanelLinks? = { null }

    /** The steps before the result of [resolution]. */
    var steps: Flow<ResolvedDashboard> = emptyFlow()
    var logs: (TimeWindow) -> List<PanelLogs> = { emptyList() }
    val earlierResolutions = mutableListOf<EarlierResolution?>()
    val windows = mutableListOf<TimeWindow>()
    val selections = mutableListOf<VariableSelection>()
    val shownEvents = MutableStateFlow(DashboardEvents())
    val eventRequests = mutableListOf<EventRequest>()
    val views = mutableListOf<DashboardView>()

    /** Comes before [opened], like the entry of the store. */
    var kept: DashboardSnapshot? = null

    /** The time between [kept] and [opened]. */
    var answerDelay: Duration = Duration.ZERO

    override fun open(
        profile: Profile,
        uid: String,
    ): Flow<FeedReading<OpenDashboard>> {
        val last = kept?.let { Dated(OpenDashboard.Snapshot(it), it.takenAt) }
        val answer =
            when (val outcome = opened) {
                is Outcome.Success -> FeedReading(Dated(outcome.value, Instant.EPOCH))
                is Outcome.Failure -> FeedReading(last.takeUnless { outcome.error.isRefusal }, problem = outcome.error)
            }
        return flow {
            emit(FeedReading(last, isLoading = true))
            delay(answerDelay)
            emit(answer)
        }
    }

    override suspend fun resolve(
        profile: Profile,
        dashboard: Dashboard,
        selection: VariableSelection,
        window: TimeWindow,
        earlier: EarlierResolution?,
    ): Outcome<ResolvedDashboard> {
        earlierResolutions += earlier
        windows += window
        selections += selection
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
        return flow {
            val first = panelStates.value
            val due = first.mapValues { (_, state) -> (state as? PanelState.Ready)?.copy(isDue = true) ?: state }
            panelStates.collect { states ->
                emit(states.mapValues { (key, state) -> if (state === first[key]) due.getValue(key) else state })
            }
        }
    }

    // A panel that is equal asks the same if all variables have the same value.
    override suspend fun samePanels(
        view: DashboardView,
        earlier: DashboardView,
    ): Set<PanelKey> {
        val isSame = view.window == earlier.window && view.resolved.values() == earlier.resolved.values()
        val before = if (isSame) earlier.resolved.panels() else emptySet()
        return (view.resolved.panels() intersect before).mapTo(mutableSetOf()) { it.key }
    }

    private fun ResolvedDashboard.values() = variables.map { it.variable.name to it.value }

    private fun ResolvedDashboard.panels() = rows.flatMapTo(mutableSetOf()) { it.panels }

    override fun events(request: EventRequest): Flow<DashboardEvents> {
        eventRequests += request
        return shownEvents.map { events ->
            events.copy(byPanel = events.byPanel.filterKeys { request.panel == null || it == request.panel })
        }
    }

    override suspend fun expressions(
        view: DashboardView,
        panel: PanelKey,
    ): List<PanelExpression> = queries.map { it.copy(window = view.window) }

    override suspend fun links(
        view: DashboardView,
        panel: PanelKey,
    ): PanelLinks? = links(view)

    override suspend fun logs(
        view: DashboardView,
        panel: PanelKey,
    ): List<PanelLogs> = logs(view.window)
}
