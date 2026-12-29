package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import javax.inject.Inject

/** Reads one panel of a view and puts its answer into the results. */
internal class PanelStates
    @Inject
    constructor(
        private val answers: PanelAnswers,
        private val results: PanelResults,
    ) {
        suspend fun read(
            panel: Panel,
            view: DashboardView,
            period: QueryPeriod,
            round: QueryRound = QueryRound(),
        ): PanelState =
            when (val outcome = answers.answer(panel = panel, view = view, period = period, round = round)) {
                is Outcome.Failure -> {
                    results.noteProblem(view, panel.key, outcome.error)
                    PanelState.Failed(outcome.error)
                }

                is Outcome.Success -> {
                    val answer = outcome.value
                    val state =
                        PanelState.Ready(
                            data = answer.data,
                            range = answer.range,
                            readAt = period.now,
                            unfiltered = answer.unfiltered,
                        )
                    state.also {
                        val result =
                            PanelResults.Result(
                                state = state,
                                points = answer.points,
                                isConfidential = answer.isConfidential,
                            )
                        results.keep(view, panel.key, result)
                    }
                }
            }
    }
