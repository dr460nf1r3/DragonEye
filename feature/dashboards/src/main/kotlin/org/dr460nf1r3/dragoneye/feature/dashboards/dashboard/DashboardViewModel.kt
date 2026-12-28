package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.dashboards.event.AnnotationResults
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkSearch
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.open.DashboardConnections
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResults
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefreshChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import org.dr460nf1r3.dragoneye.feature.dashboards.open.eventsFor
import org.dr460nf1r3.dragoneye.feature.dashboards.open.toQuery
import kotlin.time.Duration

// A fast scroll passes many panels that the user does not look at.
private const val SCROLL_REST_MILLIS = 100L

@HiltViewModel(assistedFactory = DashboardViewModel.Factory::class)
internal class DashboardViewModel
    @AssistedInject
    constructor(
        @Assisted private val key: DashboardKey,
        saved: SavedStateHandle,
        private val connections: DashboardConnections,
        private val feed: PanelFeed,
        private val links: LinkSearch,
        editor: AnnotationEditor,
    ) : ViewModel() {
        private val connection = connections.open(key, saved, viewModelScope)
        private val dashboard = connection.dashboard
        val files: PanelFiles = connections.filesOf(dashboard)
        private val widths = MutableStateFlow(emptyMap<PanelKey, Int>())
        private val refusedStar = MutableStateFlow<RefusedStar?>(null)

        /** The annotations and the alert states, with their switches. */
        val events = EventFeed(connection, feed)

        val annotationResults = AnnotationResults(dashboard, editor, viewModelScope)

        /** Null while no link to several dashboards is open. */
        val linked: StateFlow<LinkedDashboards?> = links.linked

        val state: StateFlow<DashboardState> =
            combine(
                flow = connection.loaded,
                flow2 =
                    combine(
                        connection.whileOpen(panels()).onStart { emit(dashboard.panels) },
                        events.events,
                        ::Pair,
                    ),
                flow3 = dashboard.choices,
                flow4 = combine(connection.star.onStart { emit(null) }, refusedStar, ::Pair),
            ) { loaded, (panels, events), choices, (star, refusedStar) ->
                when (loaded) {
                    LoadedDashboard.Loading -> {
                        DashboardState.Loading
                    }

                    is LoadedDashboard.Failed -> {
                        connection.problem = loaded.error
                        DashboardState.Failed(loaded.error)
                    }

                    is LoadedDashboard.Ready -> {
                        val content =
                            loaded.toContent(
                                choices = choices,
                                panels = panels,
                                events = events.eventsFor(loaded),
                                device = connection.time.zone(),
                                recent = connection.time.recentPeriod(),
                            )
                        connection.problem = content.problem
                        content.copy(
                            isStarred = star ?: content.isStarred,
                            refusedStar = refusedStar,
                        )
                    }
                }
            }.stateIn(
                scope = viewModelScope,
                started = KEEP_FOR_ROTATION,
                initialValue = DashboardState.Loading,
            )

        fun refresh() {
            refusedStar.value = null
            connection.refresh()
        }

        fun show(window: TimeWindow) {
            dashboard.change { it.copy(window = window) }
        }

        /** Null turns the refresh off. */
        fun refreshEvery(interval: Duration?) {
            dashboard.change { it.copy(refresh = RefreshChoice(interval)) }
        }

        fun choose(
            variable: String,
            value: VariableValue,
        ) {
            dashboard.change { choices ->
                val values = choices.selection.values + (variable to value)
                choices.copy(selection = choices.selection.copy(values = values))
            }
        }

        fun toggleRow(key: String) {
            dashboard.change { choices ->
                val rows = choices.toggledRows
                choices.copy(toggledRows = if (key in rows) rows - key else rows + key)
            }
        }

        fun setStarred(isStarred: Boolean) {
            val profile = dashboard.loaded?.profile ?: return
            viewModelScope.launch {
                val error = connections.setStarred(key.uid, profile, isStarred)
                refusedStar.value = error?.let { RefusedStar(key.uid, isStarred, it) }
            }
        }

        /**
         * Does nothing for a link that leaves the dashboard, because the screen follows it. Null closes the choice of
         * a link to several dashboards.
         */
        fun follow(link: ResolvedLink?) {
            links.close()
            val target = link?.target
            val profile = dashboard.loaded?.profile
            if (target is ResolvedLink.Target.OneDashboard && target.uid == key.uid) {
                dashboard.start(target.start)
            } else if (target is ResolvedLink.Target.Dashboards && profile != null) {
                with(links) {
                    viewModelScope.open(profile = profile, title = link.title, target = target, from = key.uid)
                }
            }
        }

        fun permitFeed(host: String) = connections.permitFeed(host, connection, viewModelScope)

        /** Only the visible panels are queried. The [width] is null when the panel leaves the screen. */
        fun showPanel(
            key: PanelKey,
            width: Int?,
        ) {
            widths.update { if (width == null) it - key else it + (key to width) }
        }

        override fun onCleared() {
            connections.close(key.uid)
        }

        private fun panels(): Flow<PanelResults> {
            var followed = connection.refreshes.value
            val queries =
                combine(
                    flow = connection.ready,
                    flow2 = widths.debounce(SCROLL_REST_MILLIS),
                    flow3 = dashboard.choices.map { it.refresh }.distinctUntilChanged(),
                    flow4 = connection.refreshes,
                ) { ready, widths, refresh, refreshes ->
                    ready.toQuery(widths = widths, refresh = refresh, refreshes = refreshes)
                }
            return queries
                .distinctUntilChanged()
                .transformLatest { query ->
                    val isManual = query.refreshes != followed
                    followed = query.refreshes
                    emitAll(feed.follow(query, dashboard.panels, isManual).onEach { dashboard.panels = it })
                }
        }

        @AssistedFactory
        fun interface Factory {
            fun create(key: DashboardKey): DashboardViewModel
        }
    }
