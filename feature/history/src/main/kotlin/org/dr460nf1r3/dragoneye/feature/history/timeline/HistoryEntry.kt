package org.dr460nf1r3.dragoneye.feature.history.timeline

import org.dr460nf1r3.dragoneye.core.alerts.AlertOccurrence
import java.time.Duration
import java.time.Instant

internal data class HistoryEntry(
    val occurrence: AlertOccurrence,
    val ending: Ending,
)

/** Null if nobody knows when the alert ended. */
internal fun HistoryEntry.durationAt(now: Instant): Duration? =
    when (ending) {
        is Ending.Resolved -> Duration.between(occurrence.startedAt, ending.at)
        Ending.Firing -> Duration.between(occurrence.startedAt, now)
        Ending.Missed, Ending.Unchecked -> null
    }
