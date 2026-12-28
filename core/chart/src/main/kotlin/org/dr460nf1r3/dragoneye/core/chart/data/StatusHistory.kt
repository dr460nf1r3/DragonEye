package org.dr460nf1r3.dragoneye.core.chart.data

/** What a chart shows of a status history. It is null if a row has too many [samples] for any screen. */
internal data class StatusHistory<T : Any>(
    val samples: Int,
    val shown: T?,
)
