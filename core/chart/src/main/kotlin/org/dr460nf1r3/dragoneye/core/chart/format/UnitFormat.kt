package org.dr460nf1r3.dragoneye.core.chart.format

/** Writes a number with a unit. Null [decimals] let the format choose them. */
internal fun interface UnitFormat {
    fun format(
        value: Double,
        decimals: Int?,
    ): FormattedValue
}
