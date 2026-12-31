package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ShownAlerts

/** Each start names the profile of its alerts, because only the Alertmanager of this one can get the write. */
internal sealed interface ActionEvent {
    data class Start(
        val profile: ProfileId,
        val action: AlertAction,
    ) : ActionEvent

    data class ChooseSilence(
        val profile: ProfileId,
        val alerts: List<Alert>,
    ) : ActionEvent

    data class Confirm(
        val attempt: Attempt,
    ) : ActionEvent

    /** Closes the question or the sheet without an action. */
    data object Cancel : ActionEvent

    data class Retry(
        val attempt: Attempt,
    ) : ActionEvent

    data class TakeBack(
        val notice: ActionNotice,
    ) : ActionEvent

    data class Shown(
        val notice: ActionNotice,
    ) : ActionEvent
}

/** False if the profile of the [event] can belong to another user by now. */
internal suspend fun ShownAlerts.permits(event: ActionEvent): Boolean = event.receiver?.let { hasOwner(it) } ?: true

// Null for an event that asks no server.
private val ActionEvent.receiver: ProfileId?
    get() =
        when (this) {
            is ActionEvent.Start -> profile
            is ActionEvent.ChooseSilence -> profile
            is ActionEvent.Confirm -> attempt.profile.id
            is ActionEvent.Retry -> attempt.profile.id
            is ActionEvent.TakeBack -> notice.profile?.id
            is ActionEvent.Shown, ActionEvent.Cancel -> null
        }
