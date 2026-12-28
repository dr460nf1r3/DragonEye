package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.dr460nf1r3.dragoneye.core.alerts.Alert

internal sealed interface ActionEvent {
    data class Start(
        val action: AlertAction,
    ) : ActionEvent

    data class ChooseSilence(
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
