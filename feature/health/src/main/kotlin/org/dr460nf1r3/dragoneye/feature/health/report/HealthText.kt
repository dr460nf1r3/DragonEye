package org.dr460nf1r3.dragoneye.feature.health.report

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.feature.health.R
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Writes values in the language of the phone. The [now] is the time at which the app read them. */
internal class HealthText(
    private val context: Context,
    private val locale: Locale,
    private val now: Instant,
) {
    fun string(
        @StringRes text: Int,
        vararg values: String,
    ): String = context.getString(text, *values)

    fun count(
        @PluralsRes text: Int,
        count: Int,
    ): String = context.resources.getQuantityString(text, count, count)

    fun number(number: Number): String = NumberFormat.getIntegerInstance(locale).format(number)

    fun size(bytes: Long): String = Formatter.formatShortFileSize(context, bytes)

    /** For example "3 days ago". */
    fun age(time: Instant): String {
        val past = if (time < now) time else now
        return DateUtils
            .getRelativeTimeSpanString(past.toEpochMilli(), now.toEpochMilli(), DateUtils.MINUTE_IN_MILLIS)
            .toString()
    }

    /** For example "12 days, 5 hr". The minutes of a service that runs for days are not interesting. */
    fun uptime(startedAt: Instant): String {
        val time = Duration.between(startedAt, now)
        val largest = UNITS.firstOrNull { time >= it.length } ?: return string(R.string.health_less_than_minute)
        val rest = time - largest.length.multipliedBy(time.dividedBy(largest.length))
        val next = UNITS.getOrNull(UNITS.indexOf(largest) + 1)?.takeIf { rest >= it.length }
        val format = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
        val first = largest.measure(time)
        return if (next == null) format.format(first) else format.formatMeasures(first, next.measure(rest))
    }

    fun clock(zone: ZoneId): String =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(now.atZone(zone))

    private class TimeUnit(
        val length: Duration,
        private val unit: MeasureUnit,
    ) {
        fun measure(time: Duration) = Measure(time.dividedBy(length), unit)
    }

    private companion object {
        val UNITS =
            listOf(
                TimeUnit(Duration.ofDays(1), MeasureUnit.DAY),
                TimeUnit(Duration.ofHours(1), MeasureUnit.HOUR),
                TimeUnit(Duration.ofMinutes(1), MeasureUnit.MINUTE),
            )
    }
}
