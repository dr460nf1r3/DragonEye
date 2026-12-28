package org.dr460nf1r3.dragoneye.core.chart.event

import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent

internal val ChartEvent.times: LongRange get() = start.toEpochMilli()..(end ?: start).toEpochMilli()

internal fun ChartEvent.isIn(window: LongRange): Boolean =
    times.let { it.first <= window.last && it.last >= window.first }

internal fun List<ChartEvent>.within(window: LongRange): List<ChartEvent> = filter { it.isIn(window) }

/** The rows below a chart for these events. */
internal val List<ChartEvent>.rows: Int get() =
    listOf(
        any { it is ChartEvent.Annotation },
        any { it is ChartEvent.AlertState },
    ).count { it }
