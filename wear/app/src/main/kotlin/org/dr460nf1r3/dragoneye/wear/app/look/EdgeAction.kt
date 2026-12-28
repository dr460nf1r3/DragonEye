package org.dr460nf1r3.dragoneye.wear.app.look

/** The main action of a screen, at the lower edge of the display. */
internal data class EdgeAction(
    val label: String,
    /** How the last tap ended, for TalkBack. The rest of the screen can be out of sight then. */
    val result: String? = null,
    val isAnnounced: Boolean = false,
    val isEnabled: Boolean = true,
    val onClick: () -> Unit,
)
