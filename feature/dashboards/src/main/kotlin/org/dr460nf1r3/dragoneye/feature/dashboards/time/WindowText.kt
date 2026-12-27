package org.dr460nf1r3.dragoneye.feature.dashboards.time

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The name that a person uses for the period, for example "Last 6 hours". */
@Composable
@ReadOnlyComposable
internal fun TimeWindow.text(zone: ZoneId): String {
    val locale = LocalConfiguration.current.locales[0]
    return text(LocalResources.current, zone, locale)
}

internal fun TimeWindow.text(
    resources: Resources,
    zone: ZoneId,
    locale: Locale,
): String {
    val last = toLastPeriod()
    val calendar = CalendarWindow.entries.find { it.window == this }
    return when {
        last != null -> resources.getQuantityString(last.unit, last.amount, last.amount)
        calendar != null -> resources.getString(calendar.label)
        else -> resources.getString(R.string.dashboards_from_to, from.date(zone, locale), endText(zone, locale))
    }
}

/** The time with its date, because the data of a panel can be old. */
internal fun Instant.momentText(
    zone: ZoneId,
    locale: Locale,
): String = dateTimeFormat(locale).format(atZone(zone))

private fun TimeWindow.endText(
    zone: ZoneId,
    locale: Locale,
): String {
    val isOneDay = from.toDate(zone) != null && from.toDate(zone) == to.toDate(zone)
    val end = to.toEpochMillis()
    return if (isOneDay && end != null) clockFormat(locale).format(end.atZone(zone)) else to.date(zone, locale)
}

// A text that is not in milliseconds is a relative time that has no name, so it stays as Grafana writes it.
private fun String.date(
    zone: ZoneId,
    locale: Locale,
): String = toEpochMillis()?.momentText(zone, locale) ?: this

private fun String.toDate(zone: ZoneId): LocalDate? = toEpochMillis()?.atZone(zone)?.toLocalDate()

private fun String.toEpochMillis(): Instant? = toLongOrNull()?.let(Instant::ofEpochMilli)

private fun dateTimeFormat(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)

private fun clockFormat(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)

/** The two borders that the user chose with the date and the time pickers. */
internal data class CustomPeriod(
    val start: ZonedDateTime,
    val end: ZonedDateTime,
) {
    /** Null if the period does not end after its start. */
    fun toWindow(): TimeWindow? =
        TimeWindow(
            from = start.toInstant().toEpochMilli().toString(),
            to = end.toInstant().toEpochMilli().toString(),
        ).takeIf { start < end }
}
