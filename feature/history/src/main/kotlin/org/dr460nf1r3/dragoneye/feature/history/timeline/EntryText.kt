package org.dr460nf1r3.dragoneye.feature.history.timeline

import android.content.res.Resources
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import org.dr460nf1r3.dragoneye.feature.history.R
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Writes the times and the states of the entries. The [now] is the time of the answer. */
internal class EntryText(
    private val resources: Resources,
    private val locale: Locale,
    private val zone: ZoneId,
    private val now: Instant,
) {
    /** The end has its date if it is on another day than the start. */
    fun times(entry: HistoryEntry): String {
        val start = entry.occurrence.startedAt
        return when (val ending = entry.ending) {
            is Ending.Resolved -> {
                val end = if (start.date() == ending.at.date()) clock(ending.at) else moment(ending.at)
                resources.getString(R.string.history_from_to, clock(start), end)
            }

            Ending.Firing, Ending.Missed, Ending.Unchecked -> {
                clock(start)
            }
        }
    }

    fun state(entry: HistoryEntry): String {
        val duration = entry.durationAt(now)?.let(::duration)
        return when (entry.ending) {
            is Ending.Resolved -> resources.getString(R.string.history_resolved, duration)
            Ending.Firing -> resources.getString(R.string.history_firing, duration)
            Ending.Missed -> resources.getString(R.string.history_missed)
            Ending.Unchecked -> resources.getString(R.string.history_unchecked)
        }
    }

    fun day(date: LocalDate): String =
        when (date) {
            now.date() -> resources.getString(R.string.history_today)
            now.date().minusDays(1) -> resources.getString(R.string.history_yesterday)
            else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(date)
        }

    fun moment(time: Instant): String =
        DateTimeFormatter
            .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .format(time.atZone(zone))

    private fun clock(time: Instant): String =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time.atZone(zone))

    // Two units, because nobody needs the minutes of an alert that fired for days.
    private fun duration(duration: Duration): String {
        val parts =
            sequenceOf(
                MeasureUnit.DAY to duration.toDaysPart().toInt(),
                MeasureUnit.HOUR to duration.toHoursPart(),
                MeasureUnit.MINUTE to duration.toMinutesPart(),
            ).dropWhile { (_, amount) -> amount <= 0 }
                .take(2)
                .filter { (_, amount) -> amount > 0 }
                .map { (unit, amount) -> Measure(amount, unit) }
                .toList()
        val format = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
        return when {
            parts.isEmpty() -> resources.getString(R.string.history_less_than_minute)
            parts.size == 1 -> format.formatMeasures(parts.first())
            else -> format.formatMeasures(parts.first(), parts.last())
        }
    }

    private fun Instant.date(): LocalDate = atZone(zone).toLocalDate()
}

@Composable
@ReadOnlyComposable
internal fun entryText(
    zone: ZoneId,
    now: Instant,
): EntryText =
    EntryText(
        resources = LocalResources.current,
        locale = LocalConfiguration.current.locales[0],
        zone = zone,
        now = now,
    )
