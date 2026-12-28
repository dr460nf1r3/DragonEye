package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.alerts.activeBySeverity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Stores what the app reads and draws it. It gets each answer of Alertmanager as an observer, so a refresh of the
 * notifications or an open alert list also updates the widgets.
 */
public class SurfaceReadings
    @Inject
    constructor(
        private val sources: SurfaceSources,
        private val display: SurfaceDisplay,
        private val work: SurfaceWork,
        private val clock: Clock,
    ) : AlertObserver {
        override suspend fun onAlerts(
            profile: Profile,
            answer: Outcome<List<Alert>>,
        ) {
            val active = sources.active()?.id
            val now = clock.instant()
            change { state ->
                val old = state.alerts[profile.id]
                val new = old.next(answer, now) { AlertCounts(it.activeBySeverity()) }
                if (profile.id !in state.alertProfiles(active) || new.isRepetitionOf(old)) {
                    state
                } else {
                    state.copy(alerts = state.alerts + (profile.id to new))
                }
            }
        }

        /** The user can turn the app lock on while the answer is on its way. */
        internal suspend fun onStat(
            choice: WidgetChoice.Stat,
            answer: Outcome<StatValues?>,
        ) {
            if (sources.lock.enabled.first()) return
            val now = clock.instant()
            change { state ->
                val widgets = state.statWidgets()[choice].orEmpty()
                val read = widgets.associateWith { widget -> state.stats[widget].next(answer, now) { it } }
                state.copy(stats = state.stats + read)
            }
        }

        /** The values of the panels are not public while the app lock is on, so they do not stay in the file. */
        internal suspend fun forgetStats() {
            change { it.copy(stats = emptyMap()) }
        }

        // Waits for the widgets, because Android can end the process when the caller returns.
        private suspend fun change(change: (SurfaceState) -> SurfaceState) {
            val old = sources.state()
            if (change(old) == old) return
            sources.store.update(change)
            display.redraw()
            if (old.widgets.isNotEmpty()) work.redrawAfter(FRESH_FOR)
        }

        private fun <A, T> Reading<T>?.next(
            answer: Outcome<A>,
            now: Instant,
            value: (A) -> T?,
        ): Reading<T> =
            when (answer) {
                is Outcome.Failure -> {
                    Reading(last = this?.last, problem = answer.error.toProblem())
                }

                is Outcome.Success -> {
                    val read = value(answer.value)
                    Reading(
                        last = read?.let { Dated(it, now) },
                        problem = ReadProblem.LOG_LINES.takeIf { read == null },
                    )
                }
            }

        // The open alert list reads often. The same counts again are only worth a write when the shown time is old.
        private fun <T> Reading<T>.isRepetitionOf(old: Reading<T>?): Boolean {
            val shown = old?.last
            val new = last
            if (shown == null || new == null) return this == old
            return problem == old.problem &&
                new.value == shown.value &&
                Duration.between(shown.readAt, new.readAt) in Duration.ZERO..SAME_COUNTS_FOR
        }

        private companion object {
            val SAME_COUNTS_FOR: Duration = Duration.ofMinutes(1)
        }
    }
