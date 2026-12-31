package org.dr460nf1r3.dragoneye.core.logs

import org.dr460nf1r3.dragoneye.core.model.TimeRange

/** Asks for the newest lines of a range, or for the oldest ones. */
public data class LogQuery(
    /** The UID of the data source. A panel can have another one than the profile. */
    val source: String,
    /** LogQL that gives lines and not samples. */
    val expression: String,
    /** A line at the start is in the range, and a line at the end is not. */
    val range: TimeRange,
    /** The server can permit fewer lines, see [LogPage.limit]. */
    val limit: Int = DEFAULT_LIMIT,
    val direction: Direction = Direction.BACKWARD,
) {
    /** Says which lines come first if the range has more than the limit. */
    public enum class Direction {
        /** From the end of the range to the older lines. */
        BACKWARD,

        /** From the start of the range to the newer lines. */
        FORWARD,
    }

    public companion object {
        public const val DEFAULT_LIMIT: Int = 500

        /** The limits that the user can choose. A query can have another one, for example to repeat a line. */
        public val LIMITS: IntRange = 100..2_000
    }
}
