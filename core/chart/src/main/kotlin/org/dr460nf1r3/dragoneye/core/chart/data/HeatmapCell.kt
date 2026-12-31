package org.dr460nf1r3.dragoneye.core.chart.data

/** The [count] of the values between two limits. For a bucket with a name the limits are its place. */
internal data class HeatmapCell(
    val low: Double,
    val high: Double,
    val count: Double,
    /** The place in the table of all cells. */
    val row: Int,
)
