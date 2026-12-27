package org.dr460nf1r3.dragoneye.surface.setup

internal data class SetupChoice(
    val id: String,
    val title: String,
    val detail: String?,
    val isStarred: Boolean = false,
)
