package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

/** The [key] of each row of a join, and for each table the row that it comes from or -1. */
internal data class JoinedRows(
    val key: Column,
    val sources: List<IntArray>,
)
