package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.dr460nf1r3.dragoneye.core.dashboard.PanelQueries
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import javax.inject.Inject

private const val QUERIES_AT_ONCE = 4
private val NO_DATA = PanelData(frames = emptyList(), errors = emptyMap())

/** Queries the visible panels of a view, again and again if the view has a refresh interval. */
internal class PanelExecution
    @Inject
    constructor(
        private val queries: PanelQueries,
        private val requests: PanelRequests,
        private val snapshots: SnapshotStore,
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
                val queried = panels.filter { it.sentTargets.isNotEmpty() && it.key !in view.resolved.waiting }
                var states = panels.associate { it.key to firstState(it, view, session) }
                var due = queried.filterNot { session.canReuse(it, periods.now()) }
                emit(states)
                do {
                    val period = periodOf(view)
                    answers(view, due, period).collect { answer ->
                        states = states + answer
                        emit(states)
                    }
                    if (due.any { states[it.key] is PanelState.Ready }) keepSnapshot(view, period)
                    due = queried
                } while (waitForRefresh(view))
            }

        fun expressionsOf(
            view: DashboardView,
            panel: PanelKey,
        ): List<PanelExpression> = requests.expressionsOf(view, panel, periodOf(view))

        private fun firstState(
            panel: Panel,
            view: DashboardView,
            session: PanelResults.Session,
        ): PanelState {
            val range = periodOf(view).rangeOf(view.window)
            return when {
                panel.sentTargets.isNotEmpty() -> session.results[panel.key]?.state ?: PanelState.Loading
                range == null -> PanelState.Failed(invalidPeriod(view.window))
                else -> PanelState.Ready(NO_DATA, range)
            }
        }

        private fun answers(
            view: DashboardView,
            panels: List<Panel>,
            period: QueryPeriod,
        ): Flow<Pair<PanelKey, PanelState>> =
            channelFlow {
                val permits = Semaphore(QUERIES_AT_ONCE)
                panels.forEach { panel ->
                    launch { send(panel.key to permits.withPermit { answer(view, panel, period) }) }
                }
            }

        private suspend fun answer(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
        ): PanelState =
            when (val prepared = requests.prepare(view, panel, period)) {
                is Outcome.Failure -> PanelState.Failed(prepared.error)
                is Outcome.Success -> answer(view = view, panel = panel, period = period, prepared = prepared.value)
            }

        private suspend fun answer(
            view: DashboardView,
            panel: Panel,
            period: QueryPeriod,
            prepared: PanelRequests.Prepared,
        ): PanelState {
            val request = prepared.request
            return when (val outcome = queries.run(view.profile, request)) {
                is Outcome.Failure -> {
                    PanelState.Failed(outcome.error)
                }

                is Outcome.Success -> {
                    PanelState.Ready(outcome.value, request.range, prepared.unfiltered).also { state ->
                        results.keep(
                            view = view,
                            panel = panel,
                            state = state,
                            targets = request.targets,
                            takenAt = period.now,
                        )
                    }
                }
            }
        }

        private suspend fun keepSnapshot(
            view: DashboardView,
            period: QueryPeriod,
        ) {
            val dashboard = view.resolved.dashboard
            val range = period.rangeOf(view.window)
            if (dashboard.isStarred && !dashboard.hasLineVariables && range != null) {
                snapshots.write(view.profile.id, results.snapshot(view, period.now, range))
            }
        }

        private suspend fun waitForRefresh(view: DashboardView): Boolean {
            val refresh = view.refresh?.takeIf { it.isPositive() }
            refresh?.let { delay(it) }
            return refresh != null
        }

        private fun periodOf(view: DashboardView) = periods.periodOf(view.resolved.dashboard)
    }
