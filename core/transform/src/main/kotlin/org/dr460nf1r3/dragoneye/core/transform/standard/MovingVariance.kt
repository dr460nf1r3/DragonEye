package org.dr460nf1r3.dragoneye.core.transform.standard

/**
 * The variance of the values that are in a window, with the method of Welford. A value costs the same time in a long
 * window as in a short one. Each removal adds a small error, so a caller has to [restart] the window from time to time.
 */
internal class MovingVariance {
    private var mean = 0.0
    private var squares = 0.0
    private var count = 0
    private var infinite = 0

    /** Zero without a value, and NaN as long as a value in the window is not finite. */
    val variance: Double
        get() =
            when {
                infinite > 0 -> Double.NaN
                count == 0 -> 0.0
                else -> squares / count
            }

    fun add(value: Double) {
        if (value.isFinite()) include(value) else infinite++
    }

    fun remove(value: Double) {
        if (value.isFinite()) exclude(value) else infinite--
    }

    fun restart(values: List<Double?>) {
        clear()
        infinite = 0
        values.filterNotNull().forEach(::add)
    }

    private fun clear() {
        mean = 0.0
        squares = 0.0
        count = 0
    }

    private fun include(value: Double) {
        val before = value - mean
        count++
        mean += before / count
        squares += before * (value - mean)
    }

    private fun exclude(value: Double) {
        count--
        if (count == 0) {
            clear()
        } else {
            val before = value - mean
            mean -= before / count
            squares = (squares - before * (value - mean)).coerceAtLeast(0.0)
        }
    }
}
