package org.dr460nf1r3.dragoneye.core.chart.math

/** The part of the value axis that one sample covers. The base is not zero if the series is stacked on another one. */
internal data class Extent(
    val base: Double,
    val top: Double,
)
