package org.dr460nf1r3.dragoneye.core.chart.math

/** A sample that has a place on the plot. Both values are finite. */
internal data class PlotPoint(
    val time: Long,
    val base: Double,
    val top: Double,
)
