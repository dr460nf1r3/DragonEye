package org.dr460nf1r3.dragoneye.core.chart.data

/** The [model] is null if a row has too many [samples] for any screen. */
internal data class StatusHistory(
    val samples: Int,
    val model: TimelineModel?,
)
