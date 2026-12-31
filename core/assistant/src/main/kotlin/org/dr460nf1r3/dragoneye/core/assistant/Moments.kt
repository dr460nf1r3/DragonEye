package org.dr460nf1r3.dragoneye.core.assistant

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.rangeAt
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** The time of the phone for the model. Each text has the offset of the zone, so no time has two meanings. */
public class Moments(
    private val clock: Clock,
    /** Asks each time, because the user can travel during a chat. */
    private val zone: () -> ZoneId,
) {
    internal fun now(): Instant = clock.instant()

    internal fun zone(): ZoneId = zone.invoke()

    internal fun text(
        time: Instant,
        zone: ZoneId = zone(),
    ): String = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(time.truncatedTo(ChronoUnit.MILLIS).atZone(zone))

    /** Null if a time of the [window] is not readable, or if the window ends before it starts. */
    internal fun rangeOf(window: TimeWindow): TimeRange? = window.rangeAt(now(), zone())
}

/** The first line of a result with times. */
internal fun Moments.note(): String = "It is ${text(now())} now. The times are in the zone ${zone()}."
