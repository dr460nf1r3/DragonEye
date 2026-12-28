package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.notify.ActionResult
import org.dr460nf1r3.dragoneye.core.notify.SilenceAction
import java.time.Instant

/** Changes the [silence] that ends soon. */
internal data class SilenceTouch(
    override val tag: NotificationTag,
    val silence: SilenceId,
    val action: SilenceAction,
    /** The end before the [action] if the user takes it back. */
    val undo: Instant? = null,
) : ActionTouch {
    override val isUndo get() = undo != null
    override val undoText get() = ActionText.RESTORE
    override val actionText
        get() =
            when (action) {
                SilenceAction.EXTEND_ONE_HOUR -> ActionText.EXTEND_ONE_HOUR
                SilenceAction.EXTEND_FOUR_HOURS -> ActionText.EXTEND_FOUR_HOURS
                SilenceAction.EXPIRE -> ActionText.EXPIRE
            }

    override fun undoOf(result: ActionResult): ActionTouch =
        if (result is ActionResult.SilenceChanged) copy(undo = result.before) else this
}
