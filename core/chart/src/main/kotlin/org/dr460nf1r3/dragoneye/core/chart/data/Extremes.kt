package org.dr460nf1r3.dragoneye.core.chart.data

/** The values that decide the ends of an axis. A logarithmic one needs the smallest value above zero. */
internal class Extremes {
    private var lowest = Double.POSITIVE_INFINITY
    private var highest = Double.NEGATIVE_INFINITY
    private var lowestAboveZero = Double.POSITIVE_INFINITY

    fun add(value: Double) {
        lowest = minOf(a = lowest, b = value)
        highest = maxOf(a = highest, b = value)
        if (value > 0) lowestAboveZero = minOf(a = lowestAboveZero, b = value)
    }

    fun values(): List<Double> = listOf(lowest, highest, lowestAboveZero).filter(Double::isFinite)
}
