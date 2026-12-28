package org.dr460nf1r3.dragoneye.core.dashboard.variables

/** The most panels and rows that all repeats of a dashboard add. Android needs memory for each one. */
internal const val MOST_COPIES = 1_000

/**
 * Counts what the repeats add to a dashboard. The first copy is in the place of the original, so it counts nothing, and
 * each panel and each row of the dashboard is there. The first repeats get theirs, so two loads show the same copies.
 */
internal class CopyBudget {
    private var room = MOST_COPIES

    /** True if a repeat has more values than copies. */
    var isExceeded: Boolean = false
        private set

    /** The [size] is the number of the panels and the rows in one copy, with the copy itself. */
    fun <T> take(
        values: List<T>,
        size: Int,
    ): List<T> {
        val more = (values.size - 1).coerceIn(minimumValue = 0, maximumValue = room / size)
        val taken = values.take(1 + more)
        room -= more * size
        isExceeded = isExceeded || taken.size < values.size
        return taken
    }
}
