package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

/** A period of the day by the clock on the wall. If it goes on after midnight, it belongs to the day of its [start]. */
@Serializable
public data class QuietHours(
    @Serializable(LocalTimeSerializer::class)
    val start: LocalTime,
    /** This minute is not quiet any more. The same time as the [start] is 24 hours. */
    @Serializable(LocalTimeSerializer::class)
    val end: LocalTime,
    /** The days on which it starts. */
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
)

/** The time must be in the zone where the phone is now, and not in the one of the start of the app. */
public operator fun QuietHours.contains(moment: ZonedDateTime): Boolean {
    val time = moment.toLocalTime()
    val hasStarted = moment.dayOfWeek in days && time >= start
    val isFromYesterday = moment.dayOfWeek - 1 in days && time < end
    return if (start < end) hasStarted && time < end else hasStarted || isFromYesterday
}
