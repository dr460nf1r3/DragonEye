package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

/**
 * The calls of a profile. A call is before the calls that it makes, and its level is one lower than theirs. A
 * [comparison] has the costs of the same calls in a second profile.
 * Ported from packages/grafana-flamegraph/src/FlameGraph/dataTransform.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal class Profile(
    val names: List<String>,
    val levels: IntArray,
    val baseline: Costs,
    val comparison: Costs? = null,
) {
    val size: Int get() = names.size

    /** Where the bar of each call starts, in the unit of the costs. */
    val starts: DoubleArray = DoubleArray(size)

    /** The row after the last call below each call. */
    val ends: IntArray = IntArray(size)

    val total: Double

    init {
        val nextStarts = DoubleArray((levels.maxOrNull() ?: 0) + 2)
        val open = IntArray(nextStarts.size)
        var depth = 0
        for (call in 0 until size) {
            val level = levels[call]
            while (depth > level) ends[open[--depth]] = call
            starts[call] = nextStarts[level]
            nextStarts[level + 1] = nextStarts[level]
            nextStarts[level] += widthOf(call)
            open[depth++] = call
        }
        while (depth > 0) ends[open[--depth]] = size
        total = nextStarts.first()
    }

    /** The cost of the first level in one of the two profiles. */
    fun totalOf(costs: Costs): Double = costs.totalOf(names.indices.filter { levels[it] == 0 })

    /** The cost of a [call] in both profiles together. */
    fun widthOf(call: Int): Double = baseline.total[call] + (comparison?.run { total[call] } ?: 0.0)

    /** The names from the first level to the [call]. They find it again after new data. */
    fun pathOf(call: Int): List<String> =
        buildList {
            var level = levels[call]
            for (row in call downTo 0) {
                if (levels[row] == level) {
                    add(names[row])
                    level--
                }
            }
        }.asReversed()

    fun find(path: List<String>): Int? {
        var matched = 0
        for (row in 0 until size) {
            val level = levels[row]
            if (level < matched) matched = level
            if (level == matched && names[row] == path.getOrNull(level)) matched++
            if (matched == path.size && matched > 0) return row
        }
        return null
    }
}
