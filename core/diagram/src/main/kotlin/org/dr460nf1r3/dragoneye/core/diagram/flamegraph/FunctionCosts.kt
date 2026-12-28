package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

/**
 * One entry for each name. The time of a function that calls itself counts once.
 * Ported from packages/grafana-flamegraph/src/TopTable/FlameGraphTopTableContainer.tsx of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Profile.functions(): List<FunctionCost> {
    val sums = LinkedHashMap<String, DoubleArray>()
    val open = HashMap<String, Int>()
    val stack = ArrayDeque<String>()
    for (call in 0 until size) {
        while (stack.size > levels[call]) open.merge(stack.removeLast(), -1, Int::plus)
        val name = names[call]
        val sum = sums.getOrPut(name) { DoubleArray(PARTS) }
        sum[OWN] += baseline.own[call]
        if (open.getOrDefault(name, 0) == 0) {
            sum[TOTAL] += baseline.total[call]
            sum[LATER] += comparison?.run { total[call] } ?: 0.0
        }
        open.merge(name, 1, Int::plus)
        stack += name
    }
    return sums.map { (name, sum) ->
        FunctionCost(
            name = name,
            own = sum[OWN],
            total = sum[TOTAL],
            later = comparison?.let { sum[LATER] },
        )
    }
}

private const val OWN = 0
private const val TOTAL = 1
private const val LATER = 2
private const val PARTS = 3
