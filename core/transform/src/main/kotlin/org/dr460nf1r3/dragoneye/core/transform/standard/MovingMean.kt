package org.dr460nf1r3.dragoneye.core.transform.standard

/** The mean of the values that are in a window, and zero without a value. */
internal class MovingMean {
    private var sum = 0.0
    private var count = 0

    val mean: Double get() = if (count == 0) 0.0 else sum / count

    fun add(value: Double) {
        sum += value
        count++
    }

    fun remove(value: Double) {
        sum -= value
        count--
    }
}
