package org.dr460nf1r3.dragoneye.core.chart.math

/** What the dashboard says about an axis. The data can go over a soft limit, but not over a hard one. */
internal data class AxisLimits(
    val min: Double? = null,
    val max: Double? = null,
    val softMin: Double? = null,
    val softMax: Double? = null,
    /** True if the values have no decimals, so a tick between two whole numbers would be wrong. */
    val isWhole: Boolean = false,
)
