package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationAction
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationDesk
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventFocus
import org.dr460nf1r3.dragoneye.feature.dashboards.event.isAddingAllowed
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkSearch
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.link.TouchedValue
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardConnections
import org.dr460nf1r3.dragoneye.feature.dashboards.open.KeptEvents
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelQuery
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResults
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefreshChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.open.eventsByChart
import org.dr460nf1r3.dragoneye.feature.dashboards.open.eventsFor
import org.dr460nf1r3.dragoneye.feature.dashboards.open.toQuery
import java.time.Instant

// The chart moves with the finger, and one query at its end is sufficient.
private const val GESTURE_REST_MILLIS = 300L
private const val ZOOM = "zoom"
private const val PREFILLED = "prefilled"

@HiltViewModel(assistedFactory = FullScreenPanelViewModel.Factory::class)
internal class FullScreenPanelViewModel
    @AssistedInject
    constructor(
        @Assisted screen: FullScreenPanelKey,
        saved: SavedStateHandle,
        private val connections: DashboardConnections,
        private val feed: PanelFeed,
        private val search: LinkSearch,
        services: AnnotationDesk.Services,
    ) : ViewModel() {
        private val uid = screen.uid
        private val key = PanelKey(screen.panel)
        private val connection =
            connections.open(uid = uid, start = screen.start, saved = saved, scope = viewModelScope)
        private val dashboard = connection.dashboard
        val files: PanelFiles = connections.filesOf(dashboard)

        /** Writes a file, and gives the address for another app. */
        val save: suspend (SharedFile) -> Outcome<String> = { connections.save(dashboard, it) }

        // The borders in milliseconds, which is a type that Android can save. Null shows the time of the dashboard.
        private val zoom = saved.getMutableStateFlow<LongArray?>(ZOOM, null)
        private val samples = MutableStateFlow<Int?>(null)
        val touched = TouchedValue()

        /** Null while no link to several dashboards is open. */
        val linked: StateFlow<LinkedDashboards?> = search.linked
        private var last = dashboard.panels.shown[key] ?: PanelResult()

        // The chart shows what a gesture did at once, and only the queries wait for its end.
        private val restingZoom: Flow<TimeRange?> =
            zoom.debounce { if (it == null) 0 else GESTURE_REST_MILLIS }.map { it?.toTimeRange() }
        private val events = EventFeed(connection, feed, EventFocus(key, restingZoom))

        val annotations =
            AnnotationDesk(services = services, dashboard = dashboard, panel = key, scope = viewModelScope)

        val state: StateFlow<FullScreenPanelState> =
            combine(
                flow = connection.loaded,
                flow2 = connection.whileOpen(results()).onStart { emit(last) },
                flow3 = zoom.map { it?.toTimeRange() },
                flow4 = events.events,
            ) { loaded, result, zoom, events ->
                when (loaded) {
                    LoadedDashboard.Loading -> {
                        FullScreenPanelState.Loading
                    }

                    is LoadedDashboard.Failed -> {
                        FullScreenPanelState.Failed(loaded.error)
                    }

                    is LoadedDashboard.Ready -> {
                        loaded
                            .shown(result = result, zoom = zoom, events = events)
                            .withQueries(feed, loaded.zoomedTo(zoom, key))
                    }
                }.also { connection.problem = it.problemOfStack }
            }.stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = firstState(),
            )

        init {
            addCloseable { connections.close(uid) }
        }

        // The app does not save an open form, so one that was open before the end of the process stays closed.
        init {
            val prefill = screen.prefill
            if (prefill != null && PREFILLED !in saved) {
                viewModelScope.launch {
                    connection.ready.first()
                    saved[PREFILLED] = true
                    annotations.handle(AnnotationAction.Fill(prefill))
                }
            }
        }

        fun refresh() {
            connection.refresh()
        }

        fun zoomTo(range: TimeRange) {
            zoom.value = longArrayOf(range.start.toEpochMilli(), range.end.toEpochMilli())
        }

        fun resetZoom() {
            zoom.value = null
        }

        /** Gives the dashboard the time that this panel shows. */
        fun applyRange() {
            val range = zoom.value?.toTimeRange() ?: return
            dashboard.change { it.copy(window = range.toWindow()) }
            zoom.value = null
        }

        /** Null closes the links that are open. */
        fun follow(link: ResolvedLink?) {
            touched.close()
            with(search) { viewModelScope.follow(link, dashboard, uid) }
        }

        /** The queries need the number of [samples], because more are not visible, and the events the [width] in dp. */
        fun measure(
            samples: Int,
            width: Int,
        ) {
            this.samples.value = samples
            events.measure(width)
        }

        fun permitFeed(host: String) = connections.permitFeed(host, connection, viewModelScope)

        // The panel must be there at the start of the transition from the dashboard. Its queries can come later.
        private fun firstState(): FullScreenPanelState =
            dashboard.loaded?.run {
                shown(result = last, zoom = zoom.value?.toTimeRange(), events = events.last)
            } ?: FullScreenPanelState.Loading

        private fun LoadedDashboard.Ready.shown(
            result: PanelResult,
            zoom: TimeRange?,
            events: KeptEvents,
        ): FullScreenPanelState {
            val device = connection.device.zone()
            val state = stateOf(key = key, result = result, zoom = zoom, device = device)
            return if (state is FullScreenPanelState.Content) {
                state.copy(
                    events = eventsByChart(dashboard.choices.value, events.eventsFor(this))[key],
                    isAddingAllowed = isAddingAllowed(state.panel, dashboard.choices.value),
                )
            } else {
                state
            }
        }

        private fun results(): Flow<PanelResult> {
            var followed = connection.refreshes.value
            return queries()
                .distinctUntilChanged()
                .transformLatest { query ->
                    val isManual = query.refreshes != followed
                    followed = query.refreshes
                    val start = PanelResults(query.view, shown = mapOf(key to last), opening = query.opening)
                    val results = feed.follow(query, start, isManual).map { it.shown[key] ?: PanelResult() }
                    emitAll(results.onEach { last = it })
                }
        }

        private fun queries(): Flow<PanelQuery> =
            combine(
                flow = connection.ready,
                flow2 = samples.filterNotNull().debounce(GESTURE_REST_MILLIS),
                flow3 = dashboard.choices.map { it.refresh }.distinctUntilChanged(),
                flow4 = restingZoom,
                flow5 = connection.refreshes,
            ) { ready, samples, refresh, zoom, refreshes ->
                val interval = if (zoom == null) refresh else RefreshChoice(interval = null)
                ready
                    .zoomedTo(zoom, key)
                    .toQuery(widths = mapOf(key to samples), refresh = interval, refreshes = refreshes)
            }

        @AssistedFactory
        fun interface Factory {
            fun create(screen: FullScreenPanelKey): FullScreenPanelViewModel
        }
    }

internal fun LongArray.toTimeRange() =
    TimeRange(start = Instant.ofEpochMilli(first()), end = Instant.ofEpochMilli(last()))
