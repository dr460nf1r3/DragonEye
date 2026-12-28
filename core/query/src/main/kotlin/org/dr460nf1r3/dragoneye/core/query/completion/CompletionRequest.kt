package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.model.TimeRange

public data class CompletionRequest(
    val query: String,
    /** The number of characters before the cursor. */
    val cursor: Int,
    /** Only names with samples in this period are offered. */
    val range: TimeRange,
    /** The last queries, the newest one first. */
    val history: List<String> = emptyList(),
    /** The user asked for the list, so a short word also gives metrics. */
    val isManual: Boolean = false,
) {
    init {
        require(cursor in 0..query.length) { "The cursor $cursor is not in the query" }
    }
}
