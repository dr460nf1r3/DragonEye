package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction

/** The touch of the user on an action of the notification with the [tag]. */
internal data class ActionTouch(
    val tag: NotificationTag,
    val action: NotificationAction,
    val alerts: Set<Fingerprint>,
    /** The silence of the [action] if the user takes it back. */
    val undo: SilenceId? = null,
) {
    val text: ActionText
        get() =
            when (action.takeIf { undo == null }) {
                null -> ActionText.UNDO
                NotificationAction.ACKNOWLEDGE -> ActionText.ACKNOWLEDGE
                NotificationAction.SILENCE_ONE_HOUR -> ActionText.SILENCE
            }
}
