package org.dr460nf1r3.dragoneye.data.news

import java.time.DateTimeException
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

private val FORMATS = listOf(DateTimeFormatter.RFC_1123_DATE_TIME, DateTimeFormatter.ISO_OFFSET_DATE_TIME)

// The day of the week is not necessary, and Java refuses a date with a wrong one.
private const val WEEKDAY = """(?:[a-zA-Z]+,?[ \t\r\n]+)?"""
private const val ZONE = """([a-zA-Z]+|[+\-][0-9]{4})"""
private val MAIL_DATE = Regex("""$WEEKDAY([0-9]{1,2} [a-zA-Z]{3}) ([0-9]{2}|[0-9]{4}) ([0-9:]+) $ZONE""")

private const val DIGITS_OF_SHORT_YEAR = 2

// RFC 2822 has this limit between the two centuries.
private const val FIRST_YEAR_OF_1900 = 50

private val ZONES =
    mapOf(
        "UT" to "GMT",
        "UTC" to "GMT",
        "Z" to "GMT",
        "EST" to "-0500",
        "EDT" to "-0400",
        "CST" to "-0600",
        "CDT" to "-0500",
        "MST" to "-0700",
        "MDT" to "-0600",
        "PST" to "-0800",
        "PDT" to "-0700",
    )

/** RSS has the dates of RFC 822 and Atom those of RFC 3339. Null if the [text] has neither. */
internal fun feedDate(text: String): Instant? {
    val date = MAIL_DATE.matchEntire(text)?.run { fullDate(destructured) } ?: text
    return FORMATS.firstNotNullOfOrNull { format ->
        try {
            OffsetDateTime.parse(date, format).toInstant()
        } catch (_: DateTimeException) {
            null
        }
    }
}

// Java knows no name of a zone except GMT, and only years of four digits.
private fun fullDate(parts: MatchResult.Destructured): String {
    val (day, year, time, zone) = parts
    val century = if (year.toInt() < FIRST_YEAR_OF_1900) "20" else "19"
    val fullYear = if (year.length == DIGITS_OF_SHORT_YEAR) century + year else year
    return "$day $fullYear $time ${ZONES[zone.uppercase()] ?: zone}"
}
