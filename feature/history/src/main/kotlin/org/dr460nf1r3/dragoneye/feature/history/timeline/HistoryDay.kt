package org.dr460nf1r3.dragoneye.feature.history.timeline

import java.time.LocalDate
import java.time.ZoneId

/** The alerts that started on one day. */
internal data class HistoryDay(
    val date: LocalDate,
    val entries: List<HistoryEntry>,
)

/** Keeps the order, so the newest day is first if the newest entry is first. */
internal fun List<HistoryEntry>.byDay(zone: ZoneId): List<HistoryDay> =
    groupBy { entry ->
        entry.occurrence.startedAt
            .atZone(zone)
            .toLocalDate()
    }.map { (date, entries) -> HistoryDay(date, entries) }
