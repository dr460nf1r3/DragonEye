package org.dr460nf1r3.dragoneye.core.chart.format

/** The unit of the durations below the [limit]. */
internal data class DurationStep(
    val suffix: String,
    val limit: Double = Double.POSITIVE_INFINITY,
    val divisor: Double = 1.0,
    val multiplier: Double = 1.0,
    val hasPlural: Boolean = true,
)
