package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.SilenceDraft
import org.dr460nf1r3.dragoneye.core.alerts.matcherProblem
import org.dr460nf1r3.dragoneye.core.alerts.matches
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The alerts that fire now and that the silence would cover. */
@Immutable
internal sealed interface MatchedAlerts {
    data object Loading : MatchedAlerts

    /** Alertmanager would refuse the matchers, so a number would be wrong. */
    data object NoMatchers : MatchedAlerts

    data class Found(
        val alerts: List<Alert>,
    ) : MatchedAlerts

    data class Failed(
        val error: StackError,
    ) : MatchedAlerts
}

/** The [alerts] are null while they load. */
internal fun SilenceDraft.findIn(alerts: Outcome<List<Alert>>?): MatchedAlerts =
    when {
        matchers.matcherProblem() != null -> MatchedAlerts.NoMatchers
        alerts == null -> MatchedAlerts.Loading
        alerts is Outcome.Failure -> MatchedAlerts.Failed(alerts.error)
        alerts is Outcome.Success -> MatchedAlerts.Found(alerts.value.filter(::matches))
        else -> MatchedAlerts.Loading
    }
