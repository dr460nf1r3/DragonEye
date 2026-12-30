package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.kept.SnapshotWriter
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.time.DashboardPeriods
import org.dr460nf1r3.dragoneye.core.dashboard.time.QueryPeriod
import org.dr460nf1r3.dragoneye.core.dashboard.time.invalidPeriod
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.isOutage
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

// The first view of a screen has no width of a panel yet. A dashboard with only closed rows never has one.
private val LAYOUT_TIME = 1.seconds

private val FILL_PAUSE = 15.minutes

private val NO_DATA = PanelData(frames = emptyList(), errors = emptyMap())

/**
 * Queries the visible panels of a view, again and again if the view has a refresh interval. It fills the others of a
 * starred dashboard while no visible panel waits.
 */
internal class PanelExecution
    @Inject
    constructor(
        private val reader: PanelStates,
        private val permits: QueryPermits,
        private val fill: PanelFill,
        private val snapshots: SnapshotWriter,
        private val results: PanelResults,
        private val periods: DashboardPeriods,
    ) {
        /**
         * A round starts after the one before it has all answers, so an old answer cannot replace a new one. A round
         * that asks for nothing is also saved, because the user can set a star after the first one.
         */
        fun run(view: DashboardView): Flow<Map<PanelKey, PanelState>> =
            flow {
                val session = results.open(view)
                val panels =
                    view.resolved.rows
                        .flatMap { it.panels }
                        .filter { it.key in view.widths }
                val queried = panels.filter { it.isRead && !view.resolved.isWaiting(it) }
                var due = queried.filterNot { session.canReuse(it) }
                val dueAtStart = due.mapTo(mutableSetOf()) { it.key }
                var states =
                    panels.associate { panel ->
                        val isDue = panel.key in dueAtStart
                        panel.key to firstState(panel = panel, view = view, session = session, isDue = isDue)
                    }
                val querying = MutableStateFlow(true)
                emit(states)
                coroutineScope {
                    var filling: Job? = null
                    do {
                        querying.value = true
                        var hasNews = due.isEmpty()
                        statesOf(due, view, periodOf(view)).collect { answer ->
                            states = states + answer
                            hasNews = hasNews || answer.second.isNewToStore
                            emit(states)
                        }
                        querying.value = false
                        if (hasNews) snapshots.save(view)
                        filling = filling?.takeIf { it.isActive } ?: launch { fillWhileIdle(view, querying) }
                        due = queried
                    } while (waitFor(view.refresh))
                }
            }

        private suspend fun fillWhileIdle(
            view: DashboardView,
            querying: StateFlow<Boolean>,
        ) {
            if (view.resolved.dashboard.isStarred) {
                if (view.widths.isEmpty()) delay(LAYOUT_TIME)
                fill.run(
                    view = view,
                    pause = FILL_PAUSE,
                    isEnd = { it.isOutage },
                    awaitTurn = { querying.first { !it } },
                    onResult = snapshots::save,
                )
            }
        }

        suspend fun remember(
            profile: Profile,
            snapshot: DashboardSnapshot,
        ) = results.remember(profile, snapshot)

        private fun firstState(
            panel: Panel,
            view: DashboardView,
            session: PanelResults.Session,
            isDue: Boolean,
        ): PanelState {
            val range = periodOf(view).rangeOf(view.window)
            return when {
                panel.isRead -> session.results[panel.key]?.run { state.copy(isDue = isDue) } ?: PanelState.Loading
                range == null -> PanelState.Failed(invalidPeriod(view.window))
                else -> PanelState.Ready(NO_DATA, range, periods.now())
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
                                permits.run {
                                    reader.read(panel = panel, view = view, period = period, round = round)
                                },
                        )
                    }
                }
            }

        private fun periodOf(view: DashboardView) = periods.periodOf(view.resolved.dashboard)
    }
