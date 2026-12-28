package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode

/**
 * Puts the bars of one category on top of each other. Each of the [axes] has a stack above zero and one below it, and
 * in percent each stack is a whole.
 */
internal class BarStacks(
    private val axes: IntArray,
    private val mode: Mode,
) {
    private val count = (axes.maxOrNull() ?: -1) + 1
    private val heights = Array(2) { DoubleArray(count) }
    private val totals = Array(2) { DoubleArray(count) }

    /** Calls [each] for each bar that has a [value]. */
    fun forEach(
        value: (bar: Int) -> Double?,
        each: (bar: Int, base: Double, top: Double) -> Unit,
    ) {
        (heights + totals).forEach { it.fill(0.0) }
        if (mode == Mode.PERCENT) {
            axes.forEachIndexed { bar, axis -> value(bar)?.let { totals[it.side()][axis] += it } }
        }
        axes.forEachIndexed { bar, axis ->
            value(bar)?.let { height ->
                val stack = heights[height.side()]
                val base = if (mode == Mode.NONE) 0.0 else stack[axis]
                stack[axis] = base + height
                val total = totals[height.side()][axis]
                each(bar, shareOf(base, total), shareOf(base + height, total))
            }
        }
    }

    private fun shareOf(
        height: Double,
        total: Double,
    ): Double =
        when {
            mode != Mode.PERCENT -> height
            total == 0.0 -> 0.0
            else -> height / total * if (total < 0) -1 else 1
        }
}

internal fun Double.side(): Int = if (this < 0) 1 else 0
