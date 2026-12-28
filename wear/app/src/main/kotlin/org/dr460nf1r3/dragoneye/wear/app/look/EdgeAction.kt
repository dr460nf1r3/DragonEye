package org.dr460nf1r3.dragoneye.wear.app.look

/** The main action of a screen, at the lower edge of the display. */
internal data class EdgeAction(
    val label: String,
    val isEnabled: Boolean = true,
    val onClick: () -> Unit,
)
