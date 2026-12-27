package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod

/** What the user can do from an alert. Each one writes to Alertmanager and has an undo. */
@Immutable
internal sealed interface AlertAction {
    data class Acknowledge(
        val alerts: List<Alert>,
    ) : AlertAction

    data class SilenceAlerts(
        val alerts: List<Alert>,
        val end: SilenceEnd,
        val comment: String,
    ) : AlertAction

    data class Extend(
        val silence: Silence,
        val period: SilencePeriod,
    ) : AlertAction

    data class EndSilence(
        val silence: Silence,
    ) : AlertAction
}
