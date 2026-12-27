package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What became of a touch. */
internal sealed interface ActionEnd {
    data class Silenced(
        val silence: SilenceId,
    ) : ActionEnd

    /** The silence ended, so the alerts fire again. */
    data object TakenBack : ActionEnd

    /** The notification has nothing to say any more. */
    data object Gone : ActionEnd

    data object NeedsApp : ActionEnd

    data class Failed(
        val error: StackError,
    ) : ActionEnd
}
