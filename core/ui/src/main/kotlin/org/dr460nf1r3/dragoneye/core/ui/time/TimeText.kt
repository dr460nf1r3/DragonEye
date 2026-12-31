package org.dr460nf1r3.dragoneye.core.ui.time

import android.content.res.Resources
import android.icu.text.MeasureFormat
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import org.dr460nf1r3.dragoneye.core.ui.R
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

// A line that is too long must not break between "2:30" and "PM".
private val DAY_PERIOD = Regex(" (a+)$")
private const val DATE = "yMMMd"
private const val NEAR_DATE = "EEEMMMd"
private const val FAR_DATE = "yEEEMMMd"
private const val WEEKDAY = "EEEE"
private const val DAYS_OF_WEEK = 7
private const val MILLISECONDS = "sSSS"
private const val NANOSECONDS = "sSSSSSSSSS"

/** Writes each time of the app: in the language of the [resources], in the [zone] and with the clock of the phone. */
@Immutable
public class TimeText(
    private val resources: Resources,
    private val zone: ZoneId,
    private val is24Hour: Boolean,
) {
    private val locale: Locale get() = resources.configuration.locales[0]
    private val clock: String get() = if (is24Hour) "Hm" else "hm"

    /** For example "2:30 PM". */
    public fun clock(time: Instant): String = format(clock, time)

    /** The same for a time of each day, which has no zone. */
    public fun clock(time: LocalTime): String = formatter(clock).format(time)

    /** For example "Dec 27, 2026". */
    public fun date(time: Instant): String = format(DATE, time)

    /** For example "Sunday, December 27, 2026". */
    public fun longDate(date: LocalDate): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(date)

    /**
     * For example "Dec 27, 2026, 2:30 PM". The [smallest] unit is minutes or nanoseconds. With nanoseconds, the clock
     * is for example "2:30:05.123456789 PM".
     */
    public fun moment(
        time: Instant,
        smallest: ChronoUnit = ChronoUnit.MINUTES,
    ): String = format(DATE + clock + if (smallest == ChronoUnit.NANOS) NANOSECONDS else "", time)

    /**
     * Only the clock if the [time] is on the day of [now], and for example "Sun, Dec 27, 2:30 PM" on another day. The
     * [smallest] unit is minutes or milliseconds. With milliseconds, the clock is for example "2:30:05.123 PM".
     */
    public fun nearMoment(
        time: Instant,
        now: Instant,
        smallest: ChronoUnit = ChronoUnit.MINUTES,
    ): String {
        val exact = if (smallest == ChronoUnit.MILLIS) MILLISECONDS else ""
        return format(nearDate(time, now, zone) + clock + exact, time)
    }

    /**
     * For example "12 minutes ago", or the date after a week. The clock of a server can be ahead of the phone, but
     * nothing that it tells is in the future. Android writes each age for the start of a text, so another [position]
     * needs a small letter, but not for a date, whose month keeps its capital. The [smallest] unit is minutes or
     * seconds.
     */
    public fun age(
        time: Instant,
        now: Instant,
        position: AgePosition,
        smallest: ChronoUnit = ChronoUnit.MINUTES,
    ): String {
        val end = now.toEpochMilli()
        val start = time.toEpochMilli().coerceAtMost(end)
        val text = DateUtils.getRelativeTimeSpanString(start, end, smallest.duration.toMillis()).toString()
        val isDate = end - start >= DateUtils.WEEK_IN_MILLIS
        val isUnchanged = position == AgePosition.START || isDate
        return if (isUnchanged) text else text.replaceFirstChar { it.lowercase(locale) }
    }

    /**
     * When the user did something: "Just now", "5 minutes ago", "Yesterday", "Tuesday", and the date after a week. A
     * weekday is easier to remember than a number of days.
     */
    public fun visit(
        time: Instant,
        now: Instant,
    ): String {
        val days = ChronoUnit.DAYS.between(time.atZone(zone).toLocalDate(), now.atZone(zone).toLocalDate())
        return when {
            Duration.between(time, now) < Duration.ofMinutes(1) -> resources.getString(R.string.ui_just_now)
            days < 2 -> age(time, now, AgePosition.START)
            days < DAYS_OF_WEEK -> format(WEEKDAY, time)
            else -> date(time)
        }
    }

    /**
     * For example "2 hr, 5 min". It has at most two units, because nobody needs the minutes of something that lasts for
     * days. The [smallest] unit is minutes, seconds or milliseconds. With milliseconds, a length below ten seconds has
     * the digits that a measured time needs, for example "1.2 ms" or "3 sec". One that is not [isShort] has whole
     * words, for example "2 hours, 5 minutes", for a time that the user chose.
     */
    public fun duration(
        length: Duration,
        smallest: ChronoUnit = ChronoUnit.MINUTES,
        isShort: Boolean = true,
    ): String {
        val width = if (isShort) MeasureFormat.FormatWidth.SHORT else MeasureFormat.FormatWidth.WIDE
        return DurationText(resources, width).text(length, smallest)
    }

    private fun format(
        fields: String,
        time: Instant,
    ): String = formatter(fields).format(time.atZone(zone))

    private fun formatter(fields: String): DateTimeFormatter {
        val pattern = DateFormat.getBestDateTimePattern(locale, fields).replace(DAY_PERIOD, "\u202f$1")
        return DateTimeFormatter.ofPattern(pattern, locale)
    }
}

internal fun nearDate(
    time: Instant,
    now: Instant,
    zone: ZoneId,
): String {
    val date = time.atZone(zone).toLocalDate()
    val today = now.atZone(zone).toLocalDate()
    return when {
        date == today -> ""
        date.year == today.year -> NEAR_DATE
        else -> FAR_DATE
    }
}

/** Without a [zone] it uses the one of the phone. */
@Composable
@ReadOnlyComposable
public fun timeText(zone: ZoneId = deviceZone()): TimeText =
    TimeText(resources = LocalResources.current, zone = zone, is24Hour = LocalDeviceClock.current.is24Hour)
