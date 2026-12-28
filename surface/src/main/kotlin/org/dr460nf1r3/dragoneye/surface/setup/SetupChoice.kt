package org.dr460nf1r3.dragoneye.surface.setup

import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel.Refusal

internal data class SetupChoice(
    val id: String,
    val title: String,
    val detail: String?,
    val isStarred: Boolean = false,
    /** Why the user cannot choose this panel. */
    val refusal: Refusal? = null,
)
