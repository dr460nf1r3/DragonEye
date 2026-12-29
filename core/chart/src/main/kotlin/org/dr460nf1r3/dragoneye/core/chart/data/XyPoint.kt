package org.dr460nf1r3.dragoneye.core.chart.data

/** One row of a series, which has its [place] on the horizontal axis. */
internal data class XyPoint(
    val row: Int,
    val place: Long,
    val value: Double,
    val diameter: Double,
    val color: ChartColor,
)
