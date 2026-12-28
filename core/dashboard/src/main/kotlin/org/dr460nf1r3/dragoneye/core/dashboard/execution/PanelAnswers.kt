package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import javax.inject.Inject

/** Queries one panel and puts its answer into the results. */
internal class PanelAnswers
    @Inject
    constructor(
        private val queries: PanelQueries,
        private val results: PanelResults,
    ) {
        suspend fun answer(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
        ): PanelState {
            val request = view.requestFor(panel, period) ?: return PanelState.Failed(invalidPeriod(view.window))
            return when (val outcome = queries.run(view.profile, request)) {
                is Outcome.Failure -> {
                    results.noteProblem(view, panel.key, outcome.error)
                    PanelState.Failed(outcome.error)
                }

                is Outcome.Success -> {
                    PanelState.Ready(outcome.value, request.range, period.now).also { state ->
                        results.keep(view, panel.key, PanelResults.Result(state, request.maxDataPoints))
                    }
                }
            }
        }
    }
