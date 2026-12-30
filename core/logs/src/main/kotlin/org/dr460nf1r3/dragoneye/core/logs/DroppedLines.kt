package org.dr460nf1r3.dragoneye.core.logs

import java.time.Instant

public data class DroppedLines(
    /** The server does not count all of them, so this is a minimum. */
    val count: Int,
    /** The time of the oldest one. */
    val since: Instant,
)
