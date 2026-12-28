package org.dr460nf1r3.dragoneye.data.prometheus

import java.time.Duration
import java.time.Instant

/** A period in which an alert had one state. The end is null if it still had the state at the last step. */
internal data class AlertPeriod(
    val start: Instant,
    val end: Instant?,
)

/**
 * Joins the steps in which a series has a sample. A step without a sample ends the period. A period that is shorter
 * than one step starts and ends at the same time.
 */
internal fun periodsOf(
    times: Collection<Instant>,
    step: Duration,
    lastStep: Instant,
): List<AlertPeriod> {
    val runs = mutableListOf<MutableList<Instant>>()
    times.sorted().forEach { time ->
        val run = runs.lastOrNull()?.takeIf { time <= it.last() + step }
        if (run == null) runs += mutableListOf(time) else run += time
    }
    return runs.map { AlertPeriod(start = it.first(), end = it.last().takeIf { last -> last < lastStep }) }
}
