package org.dr460nf1r3.dragoneye.surface.setup

internal data class SetupChoice(
    val id: String,
    val title: String,
    val detail: String?,
    val isStarred: Boolean = false,
    /** A widget would store a part of a log line, so the user cannot choose this panel. */
    val hasPossibleLogLines: Boolean = false,
)
