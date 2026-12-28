package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

/** What the list of the functions is sorted by. The highest cost is first. */
internal enum class FunctionOrder { OWN, TOTAL, CHANGE, NAME }

/** The functions that have the [search] in their name, in the [order]. */
internal fun List<FunctionCost>.shown(
    order: FunctionOrder,
    search: String,
    changeOf: (FunctionCost) -> Double,
): List<FunctionCost> {
    val found = filter { it.name.contains(search.trim(), ignoreCase = true) }
    return when (order) {
        FunctionOrder.OWN -> found.sortedByDescending { it.own }
        FunctionOrder.TOTAL -> found.sortedByDescending { it.total + (it.later ?: 0.0) }
        FunctionOrder.CHANGE -> found.sortedByDescending(changeOf)
        FunctionOrder.NAME -> found.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, FunctionCost::name))
    }
}
