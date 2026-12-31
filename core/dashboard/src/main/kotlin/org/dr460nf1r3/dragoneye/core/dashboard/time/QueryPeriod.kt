package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardCalendar
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

private const val NOW = "now"

/** Turns time windows into periods. All periods of one instance have the same current time. */
internal class QueryPeriod(
    val now: Instant,
    val zone: ZoneId,
    calendar: DashboardCalendar = DashboardCalendar(),
) {
    private val math =
        TimeMath(
            now = now,
            zone = zone,
            weekStart = calendar.weekStart ?: WeekFields.of(Locale.getDefault()).firstDayOfWeek,
            fiscalYearStart = calendar.fiscalYearStart,
        )

    /** Null if the window has no time that the app can read, or if it ends before it starts. */
    fun rangeOf(window: TimeWindow): TimeRange? = rangeOf(start = math.start(window.from), end = math.end(window.to))

    /** The period of a panel, which can have its own length and an offset. Grafana also ignores an invalid option. */
    fun rangeOf(
        window: TimeWindow,
        options: QueryOptions,
    ): TimeRange? {
        val shown = rangeOf(window)
        val relativeTime = options.relativeTime?.ifEmpty { null }
        val own = relativeTime?.let(::textRange)?.let(::rangeOf)
        val isRelative = NOW in window.from || NOW in window.to
        val range = if (isRelative && own != null) own else shown
        val shifted = options.timeShift?.takeIf { textRange(it) != null }?.let { length -> shift(range, length) }
        return if (relativeTime != null && own == null) shown else shifted ?: range
    }

    /** The [time] after the [step], for example `-1d`. Null if the app cannot read the step. */
    fun moved(
        time: Instant,
        step: String,
    ): Instant? = math.move(time, step, isEnd = false)

    private fun shift(
        range: TimeRange?,
        length: String,
    ): TimeRange? =
        range?.run {
            rangeOf(
                start = math.move(start, "-$length", isEnd = false),
                end = math.move(end, "-$length", isEnd = true),
            )
        }

    private fun rangeOf(
        start: Instant?,
        end: Instant?,
    ): TimeRange? = if (start != null && end != null && start < end) TimeRange(start, end) else null
}

internal fun invalidPeriod(window: TimeWindow): StackError =
    StackError.Malformed("${window.from} to ${window.to} is not a period")
