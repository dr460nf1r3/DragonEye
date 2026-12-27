package org.dr460nf1r3.dragoneye.push.notifications

import org.dr460nf1r3.dragoneye.core.notify.ActionResult

/** The touch of the user on an action of the notification with the [tag]. */
internal sealed interface ActionTouch {
    val tag: NotificationTag
    val isUndo: Boolean

    /** The text while [isUndo] is false. */
    val actionText: ActionText
    val undoText: ActionText
    val text: ActionText get() = if (isUndo) undoText else actionText

    /** The touch that takes the [result] of this one back. */
    fun undoOf(result: ActionResult): ActionTouch
}
