package org.dr460nf1r3.dragoneye.core.ui.time

import android.content.res.Resources
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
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

    /** For example "Dec 27, 2026, 2:30 PM". */
    public fun moment(time: Instant): String = format(DATE + clock, time)

    /** Only the clock if the [time] is on the day of [now], and for example "Sun, Dec 27, 2:30 PM" on another day. */
    public fun nearMoment(
        time: Instant,
        now: Instant,
    ): String {
        val date = time.atZone(zone).toLocalDate()
        val today = now.atZone(zone).toLocalDate()
        return when {
            date == today -> clock(time)
            date.year == today.year -> format(NEAR_DATE + clock, time)
            else -> format(FAR_DATE + clock, time)
        }
    }

    /**
     * For example "12 minutes ago", or the date after a week. The clock of a server can be ahead of the phone, but
     * nothing that it tells is in the future. The [smallest] unit is minutes or seconds.
     */
    public fun age(
        time: Instant,
        now: Instant,
        smallest: ChronoUnit = ChronoUnit.MINUTES,
    ): String {
        val end = now.toEpochMilli()
        val start = time.toEpochMilli().coerceAtMost(end)
        return DateUtils.getRelativeTimeSpanString(start, end, smallest.duration.toMillis()).toString()
    }

    /**
     * For example "2 hr, 5 min". It has at most two units, because nobody needs the minutes of something that lasts for
     * days. The [smallest] unit is minutes, seconds or milliseconds. With milliseconds, a length below ten seconds has
     * the digits that a measured time needs, for example "1.2 ms" or "3 sec".
     */
    public fun duration(
        length: Duration,
        smallest: ChronoUnit = ChronoUnit.MINUTES,
    ): String = DurationText(resources).text(length, smallest)

    private fun format(
        fields: String,
        time: Instant,
    ): String = formatter(fields).format(time.atZone(zone))

    private fun formatter(fields: String): DateTimeFormatter {
        val pattern = DateFormat.getBestDateTimePattern(locale, fields).replace(DAY_PERIOD, "\u202f$1")
        return DateTimeFormatter.ofPattern(pattern, locale)
    }
}

/** Without a [zone] it uses the one of the phone. */
@Composable
@ReadOnlyComposable
public fun timeText(zone: ZoneId = deviceZone()): TimeText =
    TimeText(resources = LocalResources.current, zone = zone, is24Hour = LocalDeviceClock.current.is24Hour)
