package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Duration

/** Has all lines of `dev/stack/loki-lines.json`. They are as old as the stack, which can run for some days. */
internal fun stackPeriod(): TimeRange =
    Clock.systemUTC().instant().let { now -> TimeRange(start = now - Duration.ofDays(7), end = now) }
