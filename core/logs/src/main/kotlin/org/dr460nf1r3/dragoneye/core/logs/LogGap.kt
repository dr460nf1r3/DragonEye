package org.dr460nf1r3.dragoneye.core.logs

import java.time.Instant

/** A place in a list where lines can be missing. The lines above it are not older than its [time]. */
public data class LogGap(
    /** The number of lines above it. */
    val above: Int,
    val time: Instant,
    val reason: Reason,
) {
    public sealed interface Reason {
        /** One time has as many lines as the server gives in one page, or more. */
        public data object SameTime : Reason

        /** The server left out at least [count] lines of a live tail. */
        public data class Dropped(
            val count: Int,
        ) : Reason

        /** There were more new lines than the list can hold. */
        public data object Skipped : Reason
    }
}
