package org.dr460nf1r3.dragoneye.core.dashboard.events

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.dr460nf1r3.dragoneye.core.dashboard.AlertStateSource
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.execution.QueryPermits
import org.dr460nf1r3.dragoneye.core.dashboard.execution.SnapshotWriter
import org.dr460nf1r3.dragoneye.core.dashboard.execution.waitFor
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import javax.inject.Inject

private val NO_STATES = AlertStates(byPanel = emptyMap(), isIncomplete = false)

/** Reads what the charts of a dashboard show next to their data, again and again if there is a refresh interval. */
internal class EventExecution
    @Inject
    constructor(
        private val queries: EventQueries,
        private val annotations: AnnotationSource,
        private val alerts: AlertStateSource,
        private val permits: QueryPermits,
        private val snapshots: SnapshotWriter,
        private val periods: DashboardPeriods,
    ) {
        /** A round gives one result, so the marks do not come and go while the parts of it load. */
        fun run(request: EventRequest): Flow<DashboardEvents> =
            flow {
                do {
                    val period = periods.periodOf(request.resolved.dashboard)
                    val events = period.rangeOf(request.window)?.let { read(request, period, it) } ?: DashboardEvents()
                    emit(events)
                    snapshots.eventsReady(request.view(), events, period)
                } while (waitFor(request.refresh))
            }

        private suspend fun read(
            request: EventRequest,
            period: QueryPeriod,
            range: TimeRange,
        ): DashboardEvents =
            coroutineScope {
                val states = async { alertStates(request, period, range) }
                val answers =
                    queries
                        .annotations(request, period, range)
                        .map { async { answer(request.profile, it) } }
                        .awaitAll()
                eventsOf(request.charts(), answers, states.await())
            }

        private suspend fun answer(
            profile: Profile,
            prepared: EventQueries.Prepared,
        ): AnnotationAnswer =
            when (val request = prepared.request) {
                is Outcome.Failure -> AnnotationAnswer(prepared.query, request)
                is Outcome.Success -> answer(profile, request.value)
            }

        private suspend fun answer(
            profile: Profile,
            request: AnnotationRequest,
        ): AnnotationAnswer {
            val isSupported = request.query.source != AnnotationQuery.Source.Unsupported
            val outcome =
                if (isSupported) {
                    permits.run { annotations.read(profile, request) }
                } else {
                    Outcome.Success(emptyList())
                }
            return AnnotationAnswer(request.query, outcome)
        }

        private suspend fun alertStates(
            request: EventRequest,
            period: QueryPeriod,
            range: TimeRange,
        ): Outcome<AlertStates> =
            queries.alertStates(request, period, range)?.let { permits.run { alerts.read(request.profile, it) } }
                ?: Outcome.Success(NO_STATES)
    }
