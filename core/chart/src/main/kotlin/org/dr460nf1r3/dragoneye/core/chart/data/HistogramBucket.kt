package org.dr460nf1r3.dragoneye.core.chart.data

/** Its count is in the [row] of the frame. */
internal data class HistogramBucket(
    val row: Int,
    val low: Double,
    val high: Double,
) {
    val size: Double get() = high - low
}
