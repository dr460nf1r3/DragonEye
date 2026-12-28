package org.dr460nf1r3.dragoneye.core.transform.standard

import java.time.DateTimeException
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private const val TIME_PARTS = 5
private const val TIME =
    """(?:[T ]([0-9]{1,2})(?::?([0-9]{2})(?::?([0-9]{2})(?:\.([0-9]+))?)?)?)? ?(Z|[-+][0-9]{2}(?::?[0-9]{2})?)?"""
private val YEAR_FIRST = Regex("""([0-9]{4})(?:([-/])([0-9]{1,2})(?:\2([0-9]{1,2}))?)?$TIME""")
private val COMPACT = Regex("""([0-9]{4})()([0-9]{2})([0-9]{2})$TIME""")
private val MONTH_FIRST = Regex("""([0-9]{1,2})/([0-9]{1,2})/([0-9]{4})$TIME""")

/**
 * Reads a time in one of the forms that Grafana tries when the format does not fit. A time without an offset is in the
 * [zone].
 * Ported from packages/grafana-data/src/datetime/luxon_moment_compat/moment.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun looseTimeOf(
    text: String,
    zone: ZoneId,
): ZonedDateTime? {
    val yearFirst = YEAR_FIRST.matchEntire(text) ?: COMPACT.matchEntire(text)
    val date =
        yearFirst?.run { dateOf(year = 1, month = 3, day = 4) }
            ?: MONTH_FIRST.matchEntire(text)?.run { dateOf(year = 3, month = 1, day = 2) }
    return if (date == null) mailTime(text) else date.timeIn(zone)
}

private fun MatchResult.dateOf(
    year: Int,
    month: Int,
    day: Int,
): DateParts {
    val (hour, minute, second, fraction, offset) = groupValues.takeLast(TIME_PARTS)
    return DateParts(
        year = groupValues[year].toIntOrNull(),
        month = groupValues[month].toIntOrNull() ?: 1,
        day = groupValues[day].toIntOrNull() ?: 1,
        hour = hour.toIntOrNull() ?: 0,
        minute = minute.toIntOrNull() ?: 0,
        second = second.toIntOrNull() ?: 0,
        nanosecond = nanosecondsOf(fraction),
        offset = offset.ifEmpty { null },
    )
}

// Only such a text has a comma, and a failed `parse` throws, which is slow in a long column.
private fun mailTime(text: String): ZonedDateTime? =
    try {
        if (',' in text) ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME) else null
    } catch (_: DateTimeException) {
        null
    }
