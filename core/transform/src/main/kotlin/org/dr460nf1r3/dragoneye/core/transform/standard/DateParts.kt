package org.dr460nf1r3.dragoneye.core.transform.standard

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

private const val DIGITS_OF_SECOND = 9
private const val HOURS_OF_HALF_DAY = 12

/** The parts that a text has of a time. */
internal data class DateParts(
    val year: Int? = null,
    val month: Int = 1,
    val day: Int = 1,
    /** Replaces the month and the day. */
    val dayOfYear: Int? = null,
    val hour: Int = 0,
    /** Null for an hour of a whole day. */
    val isAfternoon: Boolean? = null,
    val minute: Int = 0,
    val second: Int = 0,
    val nanosecond: Int = 0,
    val offset: String? = null,
)

/** Null without a year and for a date that does not exist. If a clock goes back, the time is the first one. */
internal fun DateParts.timeIn(zone: ZoneId): ZonedDateTime? =
    try {
        year?.let { ZonedDateTime.of(dateIn(it), timeOfDay(), zoneOr(zone)) }
    } catch (_: DateTimeException) {
        null
    }

private fun DateParts.zoneOr(zone: ZoneId): ZoneId = if (offset == null) zone else ZoneOffset.of(offset)

private fun DateParts.dateIn(year: Int): LocalDate =
    if (dayOfYear == null) LocalDate.of(year, month, day) else LocalDate.ofYearDay(year, dayOfYear)

private fun DateParts.timeOfDay() = LocalTime.of(hourOfDay(), minute, second, nanosecond)

private fun DateParts.hourOfDay(): Int {
    val start = if (isAfternoon == true) HOURS_OF_HALF_DAY else 0
    return if (isAfternoon == null) hour else hour % HOURS_OF_HALF_DAY + start
}

/** The digits after the point of a second. */
internal fun nanosecondsOf(fraction: String): Int =
    fraction.take(DIGITS_OF_SECOND).padEnd(DIGITS_OF_SECOND, '0').toInt()
