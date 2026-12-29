package org.dr460nf1r3.dragoneye.wear.app.action

import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget

/** What the user can do while the [ActionScreen] is open. */
internal data class ActionReactions(
    val onUndo: () -> Unit = {},
    val onOpen: (PhoneTarget) -> Unit = {},
    val onClose: () -> Unit = {},
)
