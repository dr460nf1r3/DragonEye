package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import javax.inject.Inject

private val NO_DATA = PanelData(frames = emptyList(), errors = emptyMap())

/** Queries the visible panels of a view, again and again if the view has a refresh interval. */
internal class PanelExecution
    @Inject
    constructor(
        private val answers: PanelAnswers,
        private val permits: QueryPermits,
        private val snapshots: SnapshotWriter,
        private val results: PanelResults,
        private val periods: DashboardPeriods,
    ) {
        /** A round starts after the one before it has all answers, so an old answer cannot replace a new one. */
        fun run(view: DashboardView): Flow<Map<PanelKey, PanelState>> =
            flow {
                val session = results.open(view)
                val panels =
                    view.resolved.rows
                        .flatMap { it.panels }
                        .filter { it.key in view.widths }
                val queried = panels.filter { it.isRead }
                var states = panels.associate { it.key to firstState(it, view, session) }
                var due = queried.filterNot { session.canReuse(it, periods.now()) }
                emit(states)
                do {
                    val period = periodOf(view)
                    statesOf(due, view, period).collect { answer ->
                        states = states + answer
                        emit(states)
                    }
                    if (due.any { states[it.key] is PanelState.Ready }) snapshots.panelsReady(view, period)
                    due = queried
                } while (waitFor(view.refresh))
            }

        private fun firstState(
            panel: Panel,
            view: DashboardView,
            session: PanelResults.Session,
        ): PanelState {
            val range = periodOf(view).rangeOf(view.window)
            return when {
                panel.isRead -> session.results[panel.key]?.state ?: PanelState.Loading
                range == null -> PanelState.Failed(invalidPeriod(view.window))
                else -> PanelState.Ready(NO_DATA, range)
            }
        }

        private fun statesOf(
            panels: List<Panel>,
            view: DashboardView,
            period: QueryPeriod,
        ): Flow<Pair<PanelKey, PanelState>> =
            channelFlow {
                val round = QueryRound()
                panels.forEach { panel ->
                    launch {
                        send(
                            panel.key to
                                permits.run { stateOf(panel = panel, view = view, period = period, round = round) },
                        )
                    }
                }
            }

        private suspend fun stateOf(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
            round: QueryRound,
        ): PanelState =
            when (val outcome = answers.answer(panel = panel, view = view, period = period, round = round)) {
                is Outcome.Failure -> {
                    PanelState.Failed(outcome.error)
                }

                is Outcome.Success -> {
                    val answer = outcome.value
                    PanelState.Ready(answer.data, answer.range).also { state ->
                        val result =
                            PanelResults.Result(
                                state = state,
                                points = answer.points,
                                takenAt = period.now,
                                isConfidential = answer.isConfidential,
                            )
                        results.keep(view, panel.key, result)
                    }
                }
            }

        private fun periodOf(view: DashboardView) = periods.periodOf(view.resolved.dashboard)
    }
