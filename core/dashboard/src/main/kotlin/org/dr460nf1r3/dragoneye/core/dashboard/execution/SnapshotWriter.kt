package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the last result of a starred dashboard. Its panels and its events are ready at different times, so each of
 * them writes a snapshot with what the other one has.
 */
@Singleton
internal class SnapshotWriter
    @Inject
    constructor(
        private val store: SnapshotStore,
        private val results: PanelResults,
    ) {
        private val lock = Mutex()
        private var kept: Pair<Any, Map<PanelKey, List<ChartEvent>>>? = null

        suspend fun panelsReady(
            view: DashboardView,
            period: QueryPeriod,
        ) {
            lock.withLock { write(view, period) }
        }

        /** The [events] of one panel do not replace those of the others, and an outage replaces nothing. */
        suspend fun eventsReady(
            view: DashboardView,
            events: DashboardEvents,
            period: QueryPeriod,
        ) {
            if (events.hasFailure) return
            lock.withLock {
                val before = eventsOf(view)
                kept = view.identity() to (before + events.byPanel).filterValues { it.isNotEmpty() }
                if (eventsOf(view) != before && results.hasResultOf(view)) write(view, period)
            }
        }

        private suspend fun write(
            view: DashboardView,
            period: QueryPeriod,
        ) {
            val range = period.rangeOf(view.window)
            val dashboard = view.resolved.dashboard
            if (dashboard.isStarred && !dashboard.hasLineVariables && range != null) {
                val events = eventsOf(view)
                store.write(view.profile.id, results.snapshot(view, period.now, range).copy(events = events))
            }
        }

        // Without an answer for the view, for example after a start of the app, the events of the snapshot stay.
        private suspend fun eventsOf(view: DashboardView): Map<PanelKey, List<ChartEvent>> =
            kept?.takeIf { it.first == view.identity() }?.second ?: savedEventsOf(view)

        private suspend fun savedEventsOf(view: DashboardView): Map<PanelKey, List<ChartEvent>> =
            store
                .read(view.profile.id, view.resolved.dashboard.uid)
                ?.takeIf { it.resolved.variables == view.resolved.variables }
                ?.events
                .orEmpty()
    }
