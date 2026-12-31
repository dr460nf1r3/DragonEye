package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.alerts.activeBySeverity
import org.dr460nf1r3.dragoneye.core.model.FRESH_FOR
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isRepetitionOf
import org.dr460nf1r3.dragoneye.core.model.next
import org.dr460nf1r3.dragoneye.core.model.then
import java.io.IOException
import java.time.Clock
import java.time.Duration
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
    ) : AlertObserver,
        ProfileData {
        override suspend fun onAlerts(
            profile: Profile,
            answer: Outcome<List<Alert>>,
        ) {
            val active = sources.active()?.id
            val now = clock.instant()
            changeFor(profile, answer) { state, valid ->
                val old = state.alerts[profile.id]
                val new = old.next(valid, now) { AlertCounts(it.activeBySeverity()) }
                if (!state.needsAlertsOf(profile.id, active) || new.isRepetitionOf(old, within = SAME_COUNTS_FOR)) {
                    state
                } else {
                    state.copy(alerts = state.alerts + (profile.id to new))
                }
            }
        }

        /** The user can turn the app lock on while the answer is on its way. */
        internal suspend fun <C : WidgetChoice.OfPanel, T> onPanel(
            profile: Profile,
            kind: PanelKind<C, T>,
            choice: C,
            answer: Outcome<T?>,
        ) {
            if (sources.lock.enabled.first()) return
            val now = clock.instant()
            changeFor(profile, answer) { state, valid ->
                val old = kind.readings(state)
                val widgets = kind.widgetsIn(state)[choice].orEmpty()
                kind.with(state, old + widgets.associateWith { widget -> old[widget].next(valid, now) { it } })
            }
        }

        /** The values of the panels are not public while the app lock is on, so they do not stay in the file. */
        internal suspend fun forgetPanels() {
            change { it.copy(stats = emptyMap(), charts = emptyMap()) }
        }

        /** The widgets lose the value also if the file cannot be written, because the pending end hides it. */
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ): Outcome<Unit> {
            val deleted =
                try {
                    sources.store.update { it.after(profile, end) }
                    Outcome.Success(Unit)
                } catch (_: IOException) {
                    Outcome.Failure(StackError.StorageFailed)
                }
            display.redraw()
            return deleted
        }

        // The user can sign out or choose another Grafana while the answer is on its way. The store runs the change
        // alone, so an answer cannot come back after the deletion.
        private suspend fun <A> changeFor(
            profile: Profile,
            answer: Outcome<A>,
            change: (SurfaceState, Outcome<A>) -> SurfaceState,
        ) {
            change { state ->
                if (sources.isCurrent(profile)) {
                    change(state, sources.logins.check(profile.id).then { answer })
                } else {
                    state
                }
            }
        }

        // Waits for the widgets, because Android can end the process when the caller returns.
        private suspend fun change(change: suspend (SurfaceState) -> SurfaceState) {
            val old = sources.state()
            if (change(old) == old) return
            sources.store.update(change)
            display.redraw()
            if (old.widgets.isNotEmpty()) work.redrawAfter(FRESH_FOR)
        }

        private companion object {
            val SAME_COUNTS_FOR: Duration = Duration.ofMinutes(1)
        }
    }
