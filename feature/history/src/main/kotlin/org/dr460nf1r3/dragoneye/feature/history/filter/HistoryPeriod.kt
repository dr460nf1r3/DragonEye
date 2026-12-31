package org.dr460nf1r3.dragoneye.feature.history.filter

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** What the history shows, by time. */
@Serializable
sealed interface HistoryPeriod {
    @Serializable
    data class Last(
        val period: LastPeriod,
    ) : HistoryPeriod

    /** The days that the user chose, in the time zone of the phone at that moment. */
    @Serializable
    data class Dates(
        val range: TimeRange,
    ) : HistoryPeriod
}

internal fun HistoryPeriod.rangeAt(now: Instant): TimeRange =
    when (this) {
        is HistoryPeriod.Last -> TimeRange(start = now - period.length, end = now)
        is HistoryPeriod.Dates -> range
    }

/** Both days are complete. The end of a query belongs to its range, so it is not the start of the day after. */
internal fun daysFrom(
    first: LocalDate,
    last: LocalDate,
    zone: ZoneId,
): TimeRange =
    TimeRange(
        start = first.atStartOfDay(zone).toInstant(),
        end =
            last
                .plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .minusMillis(1),
    )
