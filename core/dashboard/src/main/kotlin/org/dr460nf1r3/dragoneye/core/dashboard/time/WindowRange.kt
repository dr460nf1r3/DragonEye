package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant
import java.time.ZoneId

/** Null if the window has no time that the app can read, or if it ends before it starts. */
public fun TimeWindow.rangeAt(
    now: Instant,
    zone: ZoneId,
): TimeRange? = QueryPeriod(now, zone).rangeOf(this)
