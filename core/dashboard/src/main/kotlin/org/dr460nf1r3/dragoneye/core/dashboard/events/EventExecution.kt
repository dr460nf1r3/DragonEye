package org.dr460nf1r3.dragoneye.core.dashboard.events

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.execution.waitFor
import org.dr460nf1r3.dragoneye.core.dashboard.kept.SnapshotWriter
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import javax.inject.Inject

/** Reads what the charts of a dashboard show next to their data, again and again if there is a refresh interval. */
internal class EventExecution
    @Inject
    constructor(
        private val reader: EventReader,
        private val results: PanelResults,
        private val snapshots: SnapshotWriter,
        private val periods: DashboardPeriods,
    ) {
        /** A round gives one result, so the marks do not come and go while the parts of it load. */
        fun run(request: EventRequest): Flow<DashboardEvents> =
            flow {
                do {
                    val period = periods.periodOf(request.resolved.dashboard)
                    val range = period.rangeOf(request.window)
                    val events = range?.let { reader.read(request, period, it) } ?: DashboardEvents()
                    emit(events)
                    if (events.isComplete) keep(request.view(), events)
                } while (waitFor(request.refresh))
            }

        private suspend fun keep(
            view: DashboardView,
            events: DashboardEvents,
        ) {
            val hasNews = results.keepEvents(view, events.byPanel)
            if (hasNews && results.session(view)?.run { this.results.isNotEmpty() } == true) snapshots.save(view)
        }
    }
