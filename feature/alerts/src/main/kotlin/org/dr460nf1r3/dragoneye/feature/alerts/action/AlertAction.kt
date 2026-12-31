package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod

/** What the user can do from an alert. Each one writes to Alertmanager and has an undo. */
@Immutable
internal sealed interface AlertAction {
    /** One silence for all [alerts], or one for each of them if the user selected them. */
    sealed interface NewSilence : AlertAction {
        val alerts: List<Alert>
    }

    data class Acknowledge(
        override val alerts: List<Alert>,
    ) : NewSilence

    data class SilenceAlerts(
        override val alerts: List<Alert>,
        val end: SilenceEnd,
        val comment: String,
    ) : NewSilence

    data class Extend(
        val silence: Silence,
        val period: SilencePeriod,
    ) : AlertAction

    data class EndSilence(
        val silence: Silence,
    ) : AlertAction
}
