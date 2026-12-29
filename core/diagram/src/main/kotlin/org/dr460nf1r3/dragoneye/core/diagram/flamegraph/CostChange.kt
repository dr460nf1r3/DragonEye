package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import kotlin.math.round

private const val DIGITS = 10_000

/**
 * The change of a cost between two profiles with the total costs [baseline] and [comparison].
 * Ported from packages/grafana-flamegraph/src/TopTable/FlameGraphTopTableContainer.tsx of Grafana 13.4.0 (Apache-2.0).
 */
internal class CostChange(
    private val baseline: Double,
    private val comparison: Double,
) {
    /** Without costs on one side, there is nothing to compare. */
    val isComparable: Boolean get() = baseline > 0 && comparison > 0

    /** From 0 to 1. */
    fun shareBefore(cost: Double): Double = share(cost = cost, total = baseline)

    fun shareAfter(cost: Double): Double = share(cost = cost, total = comparison)

    /** Compares the shares, because one profile can have more samples. The change is infinite for a new function. */
    fun between(
        before: Double,
        after: Double,
    ): Double {
        val first = shareBefore(before)
        val second = shareAfter(after)
        return if (first == second) 0.0 else (second - first) / first
    }

    private fun share(
        cost: Double,
        total: Double,
    ): Double = if (total == 0.0) 0.0 else round(cost / total * DIGITS) / DIGITS
}
