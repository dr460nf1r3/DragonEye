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

    /** The user selected alerts, also of several profiles, and each of them gets a silence by itself. */
    sealed interface OfSelection : ActionEvent

    data class StartEach(
        val actions: List<Pair<ProfileId, AlertAction.NewSilence>>,
    ) : OfSelection

    data class ChooseSilenceOfEach(
        val selected: List<AlertsOf>,
    ) : OfSelection

    data class ConfirmEach(
        val action: SelectedAction,
    ) : OfSelection
}

/** False if a profile of the [event] can belong to another user by now. */
internal suspend fun ShownAlerts.permits(event: ActionEvent): Boolean = event.receivers.all { hasOwner(it) }

// Empty for an event that asks no server.
private val ActionEvent.receivers: List<ProfileId>
    get() =
        when (this) {
            is ActionEvent.Start -> listOf(profile)
            is ActionEvent.ChooseSilence -> listOf(profile)
            is ActionEvent.Confirm -> listOf(attempt.profile.id)
            is ActionEvent.Retry -> listOf(attempt.profile.id)
            is ActionEvent.TakeBack -> notice.changed.map { it.id }
            is ActionEvent.StartEach -> actions.map { it.first }
            is ActionEvent.ChooseSilenceOfEach -> selected.map { it.profile }
            is ActionEvent.ConfirmEach -> action.parts.map { it.profile.id }
            is ActionEvent.Shown, ActionEvent.Cancel -> emptyList()
        }
