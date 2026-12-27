package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Where the copies of a repeated panel are. The limit [perRow] is only for copies next to each other. */
@Serializable
public data class RepeatLayout(
    val isVertical: Boolean = false,
    val perRow: Int = 4,
)
