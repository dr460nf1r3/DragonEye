package org.dr460nf1r3.dragoneye.core.chart.math

/** The times of the ticks on the time axis, and the [detail] that their labels need. */
internal data class TimeTicks(
    val times: List<Long>,
    val detail: TimeDetail,
)
