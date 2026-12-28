package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkSearch
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.link.PointedValue
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardConnections
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelQuery
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResults
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefreshChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.open.toQuery
import java.time.Instant

// The chart moves with the finger, and one query at its end is sufficient.
private const val GESTURE_REST_MILLIS = 300L
private const val ZOOM = "zoom"

@HiltViewModel(assistedFactory = FullScreenPanelViewModel.Factory::class)
internal class FullScreenPanelViewModel
    @AssistedInject
    constructor(
        @Assisted("uid") private val uid: String,
        @Assisted("panel") panel: String,
        saved: SavedStateHandle,
        connections: DashboardConnections,
        private val feed: PanelFeed,
        private val search: LinkSearch,
    ) : ViewModel() {
        private val key = PanelKey(panel)
        private val connection = connections.connect(uid, saved, viewModelScope)
        private val dashboard = connection.dashboard

        // The borders in milliseconds, which is a type that Android can save. Null shows the time of the dashboard.
        private val zoom = saved.getMutableStateFlow<LongArray?>(ZOOM, null)
        private val width = MutableStateFlow<Int?>(null)
        private val pointed = MutableStateFlow<PointedValue?>(null)

        /** The value that the user touched, or null. */
        val point: StateFlow<PointedValue?> = pointed.asStateFlow()

        /** Null while no link to several dashboards is open. */
        val linked: StateFlow<LinkedDashboards?> = search.linked
        private var pointing: Job? = null
        private var last = dashboard.panels.shown[key] ?: PanelResult()

        val state: StateFlow<FullScreenPanelState> =
            combine(
                flow = connection.loaded,
                flow2 = results().onStart { emit(last) },
                flow3 = zoom.map { it?.toTimeRange() },
                flow4 = connection.snapshotClock,
            ) { loaded, result, zoom, now ->
                when (loaded) {
                    LoadedDashboard.Loading -> {
                        FullScreenPanelState.Loading
                    }

                    is LoadedDashboard.Failed -> {
                        FullScreenPanelState.Failed(loaded.error)
                    }

                    is LoadedDashboard.Ready -> {
                        content(ready = loaded, result = result, zoom = zoom, now = now)
                            .withQueries(feed, loaded.zoomedTo(zoom, key))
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

        fun show(point: DataPoint) {
            val ready = dashboard.shown ?: return
            val zoomed = ready.zoomedTo(zoom.value?.toTimeRange(), key)
            pointing?.cancel()
            pointing =
                viewModelScope.launch {
                    val links = feed.links(zoomed, key, point)
                    pointed.value = PointedValue(name = point.seriesName, text = point.text, links = links)
                }
        }

        /** Null closes the links that are open. */
        fun follow(link: ResolvedLink?) {
            pointing?.cancel()
            pointed.value = null
            with(search) { viewModelScope.follow(link, dashboard, uid) }
        }

        /** The queries need the [pixels] of the chart, because more points than that are not visible. */
        fun measure(pixels: Int) {
            width.value = pixels
        }

        // The panel must be there at the start of the transition from the dashboard. Its queries can come later.
        private fun firstState(): FullScreenPanelState =
            dashboard.loaded?.let { ready ->
                content(ready = ready, result = last, zoom = zoom.value?.toTimeRange(), now = ready.snapshot?.takenAt)
            }
                ?: FullScreenPanelState.Loading

        private fun content(
            ready: LoadedDashboard.Ready,
            result: PanelResult,
            zoom: TimeRange?,
            now: Instant?,
        ): FullScreenPanelState =
            ready.find(key)?.let { panel ->
                val device = connection.deviceZone()
                ready.toContent(panel = panel, result = result, zoom = zoom, now = now, device = device)
            } ?: if (ready.isLoading) FullScreenPanelState.Loading else FullScreenPanelState.Failed(StackError.NotFound)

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
                flow2 = width.filterNotNull().debounce(GESTURE_REST_MILLIS),
                flow3 = dashboard.choices.map { it.refresh }.distinctUntilChanged(),
                flow4 = zoom.debounce { if (it == null) 0 else GESTURE_REST_MILLIS }.map { it?.toTimeRange() },
                flow5 = connection.refreshes,
            ) { ready, width, refresh, zoom, refreshes ->
                val interval = if (zoom == null) refresh else RefreshChoice(interval = null)
                ready
                    .zoomedTo(zoom, key)
                    .toQuery(widths = mapOf(key to width), refresh = interval, refreshes = refreshes)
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
