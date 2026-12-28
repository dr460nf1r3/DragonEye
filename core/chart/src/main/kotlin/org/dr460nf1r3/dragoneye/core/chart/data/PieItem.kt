package org.dr460nf1r3.dragoneye.core.chart.data

/**
 * One value of a pie chart. The [share] of the whole is null for a value without a slice, which is below zero or is not
 * a number. The slice begins at the [start], which is a share too. The [key] is different for two values with one name.
 */
internal data class PieItem(
    val key: String,
    val value: ReducedValue,
    val share: Double?,
    val start: Double,
)

internal val PieItem.isBelowZero: Boolean get() = value.display.number < 0
