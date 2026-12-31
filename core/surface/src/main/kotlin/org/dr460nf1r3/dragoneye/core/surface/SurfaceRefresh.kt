package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.isFreshAt
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Reads what the surfaces need and nobody else has read. The [alerts] must tell the [readings] each answer, as
 * `ObservedAlertSource` does, because this class does not store the counts itself.
 */
public class SurfaceRefresh
    @Inject
    constructor(
        private val sources: SurfaceSources,
        private val alerts: AlertSource,
        private val panels: PanelSource,
        private val readings: SurfaceReadings,
        private val clock: Clock,
    ) {
        /** False if it is worth another attempt. */
        public suspend fun refresh(): Boolean {
            readAlerts()
            if (sources.lock.enabled.first()) readings.forgetPanels() else readPanels()
            val state = sources.state()
            val active = sources.active()?.id
            val counts = state.alerts.filterKeys { state.needsAlertsOf(it, active) }
            return (counts.values + state.stats.values + state.charts.values).none { it.problem?.isPassing == true }
        }

        /** True if the tile has no current value, so a refresh is useful before the next one that repeats. */
        public suspend fun isTileDue(): Boolean {
            val active = sources.active() ?: return false
            return active.alertmanagerUid != null && sources.state().alerts[active.id].isDueAt(clock.instant())
        }

        private suspend fun readAlerts() {
            val state = sources.state()
            val active = sources.active()?.id
            for (profile in sources.profiles.profiles.first()) {
                val isNeeded = profile.alertmanagerUid != null && state.needsAlertsOf(profile.id, active)
                if (isNeeded && state.alerts[profile.id].isDueAt(clock.instant())) alerts.alerts(profile)
            }
        }

        private suspend fun readPanels() {
            readPanels(PanelKind.STAT, panels::stat)
            readPanels(PanelKind.CHART, panels::chart)
        }

        private suspend fun <C : WidgetChoice.OfPanel, T> readPanels(
            kind: PanelKind<C, T>,
            read: suspend (Profile, C) -> Outcome<T?>,
        ) {
            val state = sources.state()
            val all =
                sources.profiles.profiles
                    .first()
                    .associateBy { it.id }
            val old = kind.readings(state)
            kind.widgetsIn(state).forEach { (choice, widgets) ->
                val profile = all[choice.profile]
                if (profile != null && widgets.any { old[it].isDueAt(clock.instant()) }) {
                    readings.onPanel(profile = profile, kind = kind, choice = choice, answer = read(profile, choice))
                }
            }
        }

        private fun Reading<*>?.isDueAt(now: Instant): Boolean {
            val last = this?.last
            return last == null || problem != null || !last.readAt.isFreshAt(now, DUE_AFTER)
        }

        private companion object {
            /** Less than the period of the refresh, so a value of the last run is due and one of a push is not. */
            val DUE_AFTER: Duration = Duration.ofMinutes(10)
        }
    }
