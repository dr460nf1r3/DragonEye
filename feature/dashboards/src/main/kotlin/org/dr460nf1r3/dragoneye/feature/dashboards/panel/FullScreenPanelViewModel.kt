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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationDesk
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventFocus
import org.dr460nf1r3.dragoneye.feature.dashboards.event.isAddingAllowed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardConnections
import org.dr460nf1r3.dragoneye.feature.dashboards.open.KeptEvents
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelQuery
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResults
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefreshChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.open.eventsFor
import org.dr460nf1r3.dragoneye.feature.dashboards.open.toQuery
import java.time.Instant

// The chart moves with the finger, and one query at its end is sufficient.
private const val GESTURE_REST_MILLIS = 300L
private const val ZOOM = "zoom"

@HiltViewModel(assistedFactory = FullScreenPanelViewModel.Factory::class)
internal class FullScreenPanelViewModel
    @AssistedInject
    constructor(
        @Assisted("uid") uid: String,
        @Assisted("panel") panel: String,
        saved: SavedStateHandle,
        private val connections: DashboardConnections,
        private val feed: PanelFeed,
        services: AnnotationDesk.Services,
    ) : ViewModel() {
        private val key = PanelKey(panel)
        private val connection = connections.connect(uid, saved, viewModelScope)
        private val dashboard = connection.dashboard
        val files: PanelFiles = connections.filesOf(dashboard)

        // The borders in milliseconds, which is a type that Android can save. Null shows the time of the dashboard.
        private val zoom = saved.getMutableStateFlow<LongArray?>(ZOOM, null)
        private val samples = MutableStateFlow<Int?>(null)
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
                flow4 = connection.snapshotClock,
                flow5 = events.events,
            ) { loaded, result, zoom, now, events ->
                when (loaded) {
                    LoadedDashboard.Loading -> {
                        FullScreenPanelState.Loading
                    }

                    is LoadedDashboard.Failed -> {
                        FullScreenPanelState.Failed(loaded.error)
                    }

                    is LoadedDashboard.Ready -> {
                        content(ready = loaded, result = result, zoom = zoom, now = now, events = events)
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = firstState(),
            )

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

        /** The queries need the number of [samples], because more are not visible, and the events the [width] in dp. */
        fun measure(
            samples: Int,
            width: Int,
        ) {
            this.samples.value = samples
            events.measure(width)
        }

        fun permitFeed(host: String) = connections.permitFeed(host, connection, viewModelScope)

        // The panel must be there at the start of the transition from the dashboard.
        private fun firstState(): FullScreenPanelState =
            dashboard.loaded?.let { ready ->
                content(
                    ready = ready,
                    result = last,
                    zoom = zoom.value?.toTimeRange(),
                    now = ready.snapshot?.takenAt,
                    events = events.last,
                )
            }
                ?: FullScreenPanelState.Loading

        private fun content(
            ready: LoadedDashboard.Ready,
            result: PanelResult,
            zoom: TimeRange?,
            now: Instant?,
            events: KeptEvents,
        ): FullScreenPanelState =
            ready.find(key)?.let { panel ->
                val device = connection.deviceZone()
                val shown = ready.zoomedTo(zoom, key)
                ready
                    .toContent(panel = panel, result = result, zoom = zoom, now = now, device = device)
                    .copy(
                        queries = feed.expressions(shown, key),
                        logs = feed.logs(shown, key),
                        events = events.eventsFor(ready).byPanel[key].orEmpty(),
                        isAddingAllowed = ready.isAddingAllowed(panel, dashboard.choices.value),
                    )
            } ?: FullScreenPanelState.Failed(StackError.NotFound)

        private fun results(): Flow<PanelResult> {
            var followed = connection.refreshes.value
            return queries()
                .distinctUntilChanged()
                .transformLatest { query ->
                    val isManual = query.refreshes != followed
                    followed = query.refreshes
                    val start = PanelResults(query.subject, shown = mapOf(key to last))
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
            fun create(
                @Assisted("uid") uid: String,
                @Assisted("panel") panel: String,
            ): FullScreenPanelViewModel
        }
    }

internal fun LongArray.toTimeRange() =
    TimeRange(start = Instant.ofEpochMilli(first()), end = Instant.ofEpochMilli(last()))
