package org.dr460nf1r3.dragoneye.core.logs

public data class LogPage(
    /** The newest line is the first one, in both directions of a query. */
    val lines: List<LogLine>,
    /** The number of lines that the server permitted, which is not more than the query asks for. */
    val limit: Int,
) {
    /** The range has no more lines in the direction of the query. */
    val isLast: Boolean
        get() = lines.size < limit
}
