package org.dr460nf1r3.dragoneye.core.chart.time

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** The name that a person uses for the period, for example "Last 6 hours". */
@Composable
@ReadOnlyComposable
public fun TimeWindow.text(zone: ZoneId): String = text(LocalResources.current, zone, timeText(zone))

internal fun TimeWindow.text(
    resources: Resources,
    zone: ZoneId,
    time: TimeText,
): String {
    val last = toLastPeriod()
    val calendar = CalendarWindow.entries.find { it.window == this }
    return when {
        last != null -> resources.getQuantityString(last.unit, last.amount, last.amount)
        calendar != null -> resources.getString(calendar.label)
        else -> resources.getString(R.string.chart_from_to, from.date(time), endText(zone, time))
    }
}

private fun TimeWindow.endText(
    zone: ZoneId,
    time: TimeText,
): String {
    val isOneDay = from.toDate(zone) != null && from.toDate(zone) == to.toDate(zone)
    val end = to.toEpochMillis()
    return if (isOneDay && end != null) time.clock(end) else to.date(time)
}

// A text that is not in milliseconds is a relative time that has no name, so it stays as Grafana writes it.
private fun String.date(time: TimeText): String = toEpochMillis()?.let(time::moment) ?: this

private fun String.toDate(zone: ZoneId): LocalDate? = toEpochMillis()?.atZone(zone)?.toLocalDate()

private fun String.toEpochMillis(): Instant? = toLongOrNull()?.let(Instant::ofEpochMilli)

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
