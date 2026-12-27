package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The end of an action in a notification. */
public sealed interface ActionResult {
    /** [NotificationActions.undo] takes the [silence] back. */
    public data class Done(
        val silence: SilenceId,
    ) : ActionResult

    /** The silence ended, so the alerts fire again. */
    public data object TakenBack : ActionResult

    /** The alerts ended or are silenced, so the notification can go. */
    public data object NothingToDo : ActionResult

    /** The user must decide in the app, for example because the silence would match many alerts. */
    public data object OpenApp : ActionResult

    public data class Failed(
        val error: StackError,
    ) : ActionResult
}
