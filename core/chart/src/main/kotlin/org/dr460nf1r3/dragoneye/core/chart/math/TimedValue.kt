package org.dr460nf1r3.dragoneye.core.chart.math

/** One value of a series. Null is a missing value, which a line can go on over. */
internal data class TimedValue<out T>(
    val time: Long,
    val value: T?,
)
