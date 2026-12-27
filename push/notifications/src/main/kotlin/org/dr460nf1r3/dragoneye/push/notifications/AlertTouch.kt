package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.NotificationAction

/** Creates a silence for the [alerts] of a group. */
internal data class AlertTouch(
    override val tag: NotificationTag,
    val action: NotificationAction,
    val alerts: Set<Fingerprint>,
    /** The silence of the [action] if the user takes it back. */
    val undo: SilenceId? = null,
) : ActionTouch {
    override val isUndo get() = undo != null
    override val undoText get() = ActionText.UNDO
    override val actionText
        get() =
            when (action) {
                NotificationAction.ACKNOWLEDGE -> ActionText.ACKNOWLEDGE
                NotificationAction.SILENCE_ONE_HOUR -> ActionText.SILENCE
            }

    /** The alerts that count as new after the touch. Only the end of a silence makes alerts new. */
    val newAlerts: Set<Fingerprint>
        get() = if (isUndo) alerts else emptySet()

    override fun undoOf(result: ActionResult): ActionTouch =
        if (result is ActionResult.Done) copy(undo = result.silence) else this
}
