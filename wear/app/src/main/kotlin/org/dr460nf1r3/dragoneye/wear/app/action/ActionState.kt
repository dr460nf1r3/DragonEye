package org.dr460nf1r3.dragoneye.wear.app.action

import org.dr460nf1r3.dragoneye.core.notify.NotificationAction
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget

/** What the watch asked the phone for, and what the phone did. */
internal sealed interface ActionState {
    data object Sending : ActionState

    data object TakingBack : ActionState

    data object Opening : ActionState

    data class Done(
        val action: NotificationAction,
        /** How long the undo still works. */
        val secondsLeft: Int,
    ) : ActionState

    data class Ended(
        val end: PhoneEnd,
        /** What the phone can open to go on. Null if the phone cannot help. */
        val target: PhoneTarget?,
    ) : ActionState
}
