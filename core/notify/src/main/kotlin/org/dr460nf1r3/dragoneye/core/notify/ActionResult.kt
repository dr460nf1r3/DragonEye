package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.Instant

/** The end of an action in a notification. */
public sealed interface ActionResult {
    /** [NotificationActions.undo] takes the [silence] back. */
    public data class Done(
        val silence: SilenceId,
    ) : ActionResult

    /** The silence has another end. [NotificationActions.restore] needs the end [before]. */
    public sealed interface SilenceChanged : ActionResult {
        public val before: Instant
    }

    /** The silence has a new [end]. */
    public data class Extended(
        val end: Instant,
        override val before: Instant,
    ) : SilenceChanged

    /** The user ended the silence, which would have ended by itself later. */
    public data class Ended(
        override val before: Instant,
    ) : SilenceChanged

    /** The silence ended before the user touched the action. */
    public data object SilenceOver : ActionResult

    /** Everything is as it was before the action. */
    public data object TakenBack : ActionResult

    /** The notification can go, because no alert needs the action. */
    public data class NothingToDo(
        /** The ones of the alerts that did not end. */
        val states: Set<AlertState> = emptySet(),
    ) : ActionResult

    /** The user must decide in the app, for example because the silence would match many alerts. */
    public data object OpenApp : ActionResult

    public data class Failed(
        val error: StackError,
    ) : ActionResult
}
