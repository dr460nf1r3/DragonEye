package org.dr460nf1r3.dragoneye.feature.alerts.detail

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.ShownAlert

@Immutable
internal sealed interface AlertDetailState {
    data object Loading : AlertDetailState

    data class Failed(
        val error: StackError,
    ) : AlertDetailState

    data class Content(
        val fingerprint: Fingerprint,
        val loaded: AlertFeed.State.Loaded,
        /** Null if the alert does not fire. */
        val alert: Alert?,
        val silences: List<Silence>,
        val occurrences: Occurrences,
    ) : AlertDetailState
}

internal fun AlertFeed.State.toDetailState(
    fingerprint: Fingerprint,
    occurrences: Occurrences,
): AlertDetailState =
    when (this) {
        AlertFeed.State.Loading -> {
            AlertDetailState.Loading
        }

        AlertFeed.State.NoProfile, AlertFeed.State.NoAlertmanager -> {
            AlertDetailState.Failed(StackError.NotFound)
        }

        is AlertFeed.State.Failed -> {
            AlertDetailState.Failed(error)
        }

        is AlertFeed.State.Loaded -> {
            val alert = alerts.find { it.fingerprint == fingerprint }
            AlertDetailState.Content(
                fingerprint = fingerprint,
                loaded = this,
                alert = alert,
                silences = alert?.silencedBy.orEmpty().mapNotNull(silences::get),
                occurrences = occurrences.before(alert?.startedAt),
            )
        }
    }

internal fun AlertDetailState.shown(): ShownAlert? = (this as? AlertDetailState.Content)?.alert?.let(::ShownAlert)
