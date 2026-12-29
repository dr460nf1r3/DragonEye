package org.dr460nf1r3.dragoneye.core.chart.math

import java.time.Duration

/** The shortest and the longest window of a horizontal axis, and the [bounds] that the window does not leave. */
internal data class ViewReach(
    val lengths: LongRange,
    val bounds: LongRange? = null,
)

/** Prometheus has no useful data below some seconds. */
internal val TIME_REACH: ViewReach =
    ViewReach(lengths = Duration.ofSeconds(10).toMillis()..Duration.ofDays(3660).toMillis())
