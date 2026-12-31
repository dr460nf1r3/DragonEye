package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.events.EventReader
import org.dr460nf1r3.dragoneye.core.dashboard.events.charts
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelAnswers
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelFill
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelRequests
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelResults
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelStates
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isEndOfEarlierValue
import org.dr460nf1r3.dragoneye.core.model.isOfOneRequest
import javax.inject.Inject
import kotlin.time.Duration

// The width in dp of a chart on a phone, because no screen gives one.
private const val USUAL_WIDTH = 400

/** Each run has its own results, because the ones of the app belong to the dashboard on the screen. */
internal class UnseenPanels
    @Inject
    constructor(
        private val answers: PanelAnswers,
        private val writer: KeptWriter,
        private val periods: DashboardPeriods,
        private val requests: PanelRequests,
        private val events: EventReader,
    ) {
        suspend fun fill(
            view: DashboardView,
            last: DashboardSnapshot?,
        ): Outcome<Unit> {
            val results = PanelResults(periods, owners = null)
            last?.let { results.remember(view.profile, it) }
            results.open(view)
            val errors = mutableListOf<StackError>()
            var news = 0
            val end =
                PanelFill(
                    reader = PanelStates(answers, results),
                    results = results,
                    periods = periods,
                    requests = requests,
                ).run(
                    view = view,
                    pause = Duration.ZERO,
                    isEnd = { error -> errors.add(error) && !error.isOfOneRequest },
                    onResult = { news++ },
                )
            val answers = news - errors.count { it.isEndOfEarlierValue }
            val failure = end ?: errors.firstOrNull { !it.isLimitOfApp }.takeIf { answers <= 0 }
            if (end == null && (news > 0 || failure == null)) {
                readEvents(view, results)
                SnapshotWriter(writer = writer, results = results, periods = periods, requests = requests).save(view)
            }
            return failure?.let { Outcome.Failure(it) } ?: Outcome.Success(Unit)
        }

        // The events have no error of their own here. Without an answer, the phone keeps the ones that it has.
        private suspend fun readEvents(
            view: DashboardView,
            results: PanelResults,
        ) {
            val dashboard = view.resolved.dashboard
            val period = periods.periodOf(dashboard)
            val range = period.rangeOf(view.window)
            val request =
                EventRequest(
                    profile = view.profile,
                    resolved = view.resolved,
                    window = view.window,
                    refresh = null,
                    queries = dashboard.annotations,
                    hasAlertStates = true,
                    width = USUAL_WIDTH,
                )
            if (range != null && request.charts().isNotEmpty()) {
                val answer = events.read(request, period, range)
                if (answer.isComplete) results.keepEvents(view, answer)
            }
        }
    }
