package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.Serializable
import java.time.Instant

/** The period that a panel or a query shows. */
@Serializable
public data class TimeRange(
    @Serializable(InstantSerializer::class)
    val start: Instant,
    @Serializable(InstantSerializer::class)
    val end: Instant,
) {
    init {
        require(start < end) { "A time range must end after it starts: $start to $end" }
    }
}
