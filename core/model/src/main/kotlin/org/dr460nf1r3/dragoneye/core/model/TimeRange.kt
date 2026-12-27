package org.dr460nf1r3.dragoneye.core.model

import java.time.Instant

/** The period that a panel or a query shows. */
public data class TimeRange(
    val start: Instant,
    val end: Instant,
) {
    init {
        require(start < end) { "A time range must end after it starts: $start to $end" }
    }
}
