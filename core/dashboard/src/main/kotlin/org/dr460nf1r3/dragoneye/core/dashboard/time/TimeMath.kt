package org.dr460nf1r3.dragoneye.core.dashboard.time

import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

private const val NOW = "now"
private const val ANCHOR_END = "||"
private const val MONTHS_OF_A_QUARTER = 3L
private const val MONTHS_OF_A_YEAR = 12L
private const val FISCAL_QUARTER = "fQ"
private const val FISCAL_YEAR = "fy"
private val EPOCH_MILLISECONDS = Regex("[0-9]{1,15}")
private val DATE = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")
private val SPACE = Regex("""[ \t\r\n]""")

// The limit of the digits keeps the result in the range of `Instant`.
private val STEP = Regex("([+-])([0-9]{0,5})f?([smhdwMQy])|/(?:0{0,4}1)?(f[Qy]|[smhdwMQy])")

// The times that have at most 15 digits. A later one has no milliseconds, or no length to an early one.
private val READABLE = Instant.ofEpochMilli(-999_999_999_999_999)..Instant.ofEpochMilli(999_999_999_999_999)

/**
 * Reads the times that Grafana writes, for example `now-1d/d`. A text that is not a time gives null. A fiscal unit such
 * as `fy` only differs from the unit without `f` when the text rounds the time.
 *
 * Ported from packages/grafana-data/src/datetime/datemath.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class TimeMath(
    private val now: Instant,
    private val zone: ZoneId,
    private val weekStart: DayOfWeek,
    private val fiscalYearStart: Month = Month.JANUARY,
) {
    /** Rounds down, so `now/d` is the first millisecond of the day. */
    fun start(text: String): Instant? = read(text, isEnd = false)

    /** Rounds up, so `now/d` is the last millisecond of the day. */
    fun end(text: String): Instant? = read(text, isEnd = true)

    /** Moves [instant] by steps without the word "now", for example `-1d`. */
    fun move(
        instant: Instant,
        steps: String,
        isEnd: Boolean,
    ): Instant? {
        val text = steps.replace(SPACE, "")
        val found = STEP.findAll(text).toList()
        val isReadable = found.isNotEmpty() && found.sumOf { it.value.length } == text.length
        return if (isReadable) moved(instant, found, isEnd) else null
    }

    private fun moved(
        instant: Instant,
        steps: List<MatchResult>,
        isEnd: Boolean,
    ): Instant? =
        try {
            steps.fold(instant.atZone(zone)) { time, step -> time.after(step, isEnd) }.toInstant()
        } catch (_: DateTimeException) {
            null
        }

    private fun read(
        text: String,
        isEnd: Boolean,
    ): Instant? {
        val isRelative = text.startsWith(NOW)
        val anchor = if (isRelative) now else readAbsolute(text.substringBefore(ANCHOR_END))
        val steps =
            if (isRelative) {
                text.removePrefix(NOW)
            } else {
                text
                    .substringAfter(ANCHOR_END, missingDelimiterValue = "")
            }
        val time = if (steps.isEmpty()) anchor else anchor?.let { move(it, steps, isEnd) }
        return time?.takeIf { it in READABLE }
    }

    private fun readAbsolute(text: String): Instant? =
        try {
            when {
                EPOCH_MILLISECONDS.matches(text) -> Instant.ofEpochMilli(text.toLong())
                DATE.matches(text) -> LocalDate.parse(text).atStartOfDay(zone).toInstant()
                else -> readDateTime(text.replace(' ', newChar = 'T'))
            }
        } catch (_: DateTimeException) {
            null
        }

    private fun readDateTime(text: String): Instant {
        val time = DateTimeFormatter.ISO_DATE_TIME.parseBest(text, OffsetDateTime::from, LocalDateTime::from)
        return if (time is OffsetDateTime) time.toInstant() else LocalDateTime.from(time).atZone(zone).toInstant()
    }

    private fun ZonedDateTime.after(
        step: MatchResult,
        isEnd: Boolean,
    ): ZonedDateTime {
        val (sign, digits, unit, roundedUnit) = step.destructured
        val amount = if (digits.isEmpty()) 1 else digits.toLong()
        return when {
            sign == "-" -> plusUnits(-amount, unit)
            sign == "+" -> plusUnits(amount, unit)
            isEnd -> roundedDown(roundedUnit).plusUnits(1, roundedUnit).minus(1, ChronoUnit.MILLIS)
            else -> roundedDown(roundedUnit)
        }
    }

    private fun ZonedDateTime.roundedDown(unit: String): ZonedDateTime {
        val date = toLocalDate()
        return when (unit) {
            "s" -> truncatedTo(ChronoUnit.SECONDS)
            "m" -> truncatedTo(ChronoUnit.MINUTES)
            "h" -> truncatedTo(ChronoUnit.HOURS)
            "d" -> date.atStartOfDay(zone)
            "w" -> date.with(TemporalAdjusters.previousOrSame(weekStart)).atStartOfDay(zone)
            "M" -> date.withDayOfMonth(1).atStartOfDay(zone)
            FISCAL_QUARTER -> fiscalStart(MONTHS_OF_A_QUARTER)
            FISCAL_YEAR -> fiscalStart(MONTHS_OF_A_YEAR)
            "Q" -> date.with(date.month.firstMonthOfQuarter()).withDayOfMonth(1).atStartOfDay(zone)
            else -> date.withDayOfYear(1).atStartOfDay(zone)
        }
    }

    // A fiscal year has periods of 3 or 12 months, which start with its first month.
    private fun ZonedDateTime.fiscalStart(months: Long): ZonedDateTime {
        val passed = (monthValue - fiscalYearStart.value + MONTHS_OF_A_YEAR) % months
        return toLocalDate().minusMonths(passed).withDayOfMonth(1).atStartOfDay(zone)
    }
}

private fun ZonedDateTime.plusUnits(
    amount: Long,
    unit: String,
): ZonedDateTime =
    when (unit) {
        "s" -> plusSeconds(amount)
        "m" -> plusMinutes(amount)
        "h" -> plusHours(amount)
        "d" -> plusDays(amount)
        "w" -> plusWeeks(amount)
        "M" -> plusMonths(amount)
        "Q", FISCAL_QUARTER -> plusMonths(amount * MONTHS_OF_A_QUARTER)
        else -> plusYears(amount)
    }
