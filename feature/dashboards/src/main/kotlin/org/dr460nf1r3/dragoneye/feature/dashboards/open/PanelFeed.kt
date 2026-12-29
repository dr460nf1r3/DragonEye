package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.Flow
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
        /**
         * Continues with the results in [start] if they are for the same subject. The flow ends when the view has no
         * refresh interval.
         */
        fun follow(
            query: PanelQuery,
            start: PanelResults,
            isManual: Boolean,
        ): Flow<PanelResults> =
            if (query.snapshot != null) {
                flowOf(query.snapshot.toResults(query.subject))
            } else {
                val shown = if (start.subject == query.subject) start.shown else emptyMap()
                val asked = query.view.queriedPanels()
                val awaited = if (isManual) asked else emptySet()
                follow(
                    view = query.view,
                    start = PanelResults(subject = query.subject, shown = shown, asked = asked, awaited = awaited),
                )
            }

        fun events(request: EventRequest): Flow<DashboardEvents> = viewer.events(request)

        suspend fun expressions(
            ready: LoadedDashboard.Ready,
            panel: PanelKey,
        ): List<PanelExpression> = viewer.expressions(ready.toView(widths = emptyMap(), refresh = null), panel)

        /** Null if there is no such panel. */
        suspend fun links(
            ready: LoadedDashboard.Ready,
            panel: PanelKey,
        ): PanelLinks? = viewer.links(ready.toView(widths = emptyMap(), refresh = null), panel)

        suspend fun logs(
            ready: LoadedDashboard.Ready,
            panel: PanelKey,
        ): List<PanelLogs> = viewer.logs(ready.toView(widths = emptyMap(), refresh = null), panel)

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

        private fun DashboardView.queriedPanels(): Set<PanelKey> =
            resolved.rows
                .flatMap { it.panels }
                .filter { panel -> panel.key in widths && panel.isRead }
                .mapTo(mutableSetOf()) { it.key }
    }
