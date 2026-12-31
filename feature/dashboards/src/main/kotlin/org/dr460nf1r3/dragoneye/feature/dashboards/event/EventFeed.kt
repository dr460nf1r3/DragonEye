package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardConnection
import org.dr460nf1r3.dragoneye.feature.dashboards.open.KeptEvents
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.eventSubject
import org.dr460nf1r3.dragoneye.feature.dashboards.open.intervalFor
import org.dr460nf1r3.dragoneye.feature.dashboards.open.switched
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.zoomedTo

/**
 * What the charts of a screen show next to their data. Each chart needs the events of the whole time, so they do not
 * depend on the panels that are visible.
 */
internal class EventFeed(
    private val connection: DashboardConnection,
    private val feed: PanelFeed,
    private val focus: EventFocus? = null,
) {
    private val dashboard = connection.dashboard
    private val width = MutableStateFlow<Int?>(null)

    var last: KeptEvents = dashboard.events
        private set

    val events: Flow<KeptEvents>
        get() =
            connection
                .whileOpen(rounds().flatMapLatest(::answersTo))
                .onStart { emit(last) }

    /** The [width] in dp of the space for the charts, because more steps than that are not visible. */
    fun measure(width: Int) {
        this.width.value = width
    }

    fun handle(action: EventAction) {
        when (action) {
            is EventAction.Measure -> {
                measure(action.width)
            }

            is EventAction.SwitchQuery -> {
                dashboard.change { it.copy(annotations = it.annotations + (action.name to action.isOn)) }
            }

            is EventAction.SwitchAlertStates -> {
                dashboard.change { it.copy(hasAlertStates = action.isOn) }
            }
        }
    }

    // A query needs all values of the variables, and each round is only for the last ones. A snapshot has all of them.
    private fun rounds(): Flow<Round> =
        combine(
            flow = connection.ready.filter { it.snapshot != null || !it.isLoading },
            flow2 = focus?.zoom ?: flowOf(null),
            flow3 = width.filterNotNull(),
            flow4 = dashboard.choices,
            flow5 = combine(flow = connection.refreshes, flow2 = dashboard.annotationChanges, transform = ::Pair),
        ) { ready, zoom, width, _, changes -> ready.toRound(zoom = zoom, width = width, changes = changes) }
            .distinctUntilChanged()

    private fun answersTo(round: Round): Flow<KeptEvents> {
        val answers = round.saved?.let(::flowOf) ?: feed.events(round.request)
        return answers.map { KeptEvents(subject = round.subject, events = it) }.onEach(::keep)
    }

    // The answer for one panel is not the one of the dashboard.
    private fun keep(events: KeptEvents) {
        last = events
        if (focus == null) dashboard.events = events
    }

    private fun LoadedDashboard.Ready.toRound(
        zoom: TimeRange?,
        width: Int,
        changes: Pair<Int, Int>,
    ): Round {
        val shown = if (focus == null) this else zoomedTo(zoom, focus.panel)
        val choices = dashboard.choices.value
        return Round(
            subject = eventSubject,
            request =
                EventRequest(
                    profile = profile,
                    resolved = shown.resolved,
                    window = shown.window,
                    refresh = if (zoom == null) choices.refresh.intervalFor(resolved.dashboard) else null,
                    queries = choices.switched(resolved.dashboard.annotations),
                    hasAlertStates = choices.hasAlertStates,
                    width = width,
                    panel = focus?.panel,
                ),
            saved = snapshot?.let { DashboardEvents(byPanel = it.events, notices = it.eventNotices) },
            changes = changes,
            opening = opening,
        )
    }

    /** Two equal rounds need one run. */
    private data class Round(
        val subject: Any,
        val request: EventRequest,
        /** The events of a snapshot, which has no server to ask. */
        val saved: DashboardEvents?,
        val changes: Pair<Int, Int>,
        val opening: Int,
    )
}
