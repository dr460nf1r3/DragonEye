package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

/** What each call of a profile needs with all calls below it, and what it needs [own]. */
internal class Costs(
    val total: DoubleArray,
    val own: DoubleArray,
) {
    fun totalOf(calls: Iterable<Int>): Double = calls.sumOf(total::get)
}
