package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import javax.inject.Inject

/** Turns the states that the viewer gives for one view into the results that a screen keeps. */
internal class PanelFeed
    @Inject
    constructor(
        private val viewer: DashboardViewer,
    ) {
        /** The results in [last] that are also right for the dashboard. A snapshot only has its own. */
        suspend fun resultsFor(
            ready: LoadedDashboard.Ready,
            last: PanelResults,
        ): PanelResults = ready.savedResults() ?: resultsFor(ready.toView(), last)

        /**
         * Continues with the results in [start] that are also right for the [query]. The flow ends when the view has no
         * refresh interval.
         */
        fun follow(
            query: PanelQuery,
            start: PanelResults,
            isManual: Boolean,
        ): Flow<PanelResults> =
            if (query.snapshot != null) {
                flowOf(query.snapshot.toResults(query.view, query.opening))
            } else {
                flow {
                    val results = resultsFor(query.view, start)
                    emitAll(follow(query.view, results.askedFor(query, isManual)))
                }
            }

        fun events(request: EventRequest): Flow<DashboardEvents> = viewer.events(request)

        suspend fun expressions(
            ready: LoadedDashboard.Ready,
            panel: PanelKey,
        ): List<PanelExpression> = viewer.expressions(ready.toView(), panel)

        /** Null if there is no such panel. */
        suspend fun links(
            ready: LoadedDashboard.Ready,
            panel: PanelKey,
        ): PanelLinks? = viewer.links(ready.toView(), panel)

        suspend fun logs(
            ready: LoadedDashboard.Ready,
            panel: PanelKey,
        ): List<PanelLogs> = viewer.logs(ready.toView(), panel)

        private suspend fun resultsFor(
            view: DashboardView,
            last: PanelResults,
        ): PanelResults =
            when {
                last.view == null -> PanelResults(view = view, opening = last.opening)
                last.view.subject == view.subject -> last
                else -> last.movedTo(view, viewer.samePanels(view, earlier = last.view))
            }

        private fun follow(
            view: DashboardView,
            start: PanelResults,
        ): Flow<PanelResults> =
            flow {
                var results = start
                var before: Map<PanelKey, PanelState>? = null
                emit(results)
                viewer.panels(view).collect { states ->
                    results = results.after(states, before)
                    before = states
                    emit(results)
                }
                emit(results.copy(awaited = emptySet()))
            }

        // A new opening asks again for what is on the screen, so it counts as a refresh for the panels with an answer.
        private fun PanelResults.askedFor(
            query: PanelQuery,
            isManual: Boolean,
        ): PanelResults {
            val asked = query.view.queriedPanels()
            val awaited =
                when {
                    isManual -> asked
                    opening != query.opening -> asked.filterTo(mutableSetOf()) { shown[it]?.answer != null }
                    else -> awaited intersect asked
                }
            return copy(asked = asked, awaited = awaited, opening = query.opening)
        }

        private fun DashboardView.queriedPanels(): Set<PanelKey> =
            resolved.rows
                .flatMap { it.panels }
                .filter { panel -> panel.key in widths && panel.isRead }
                .mapTo(mutableSetOf()) { it.key }
    }
