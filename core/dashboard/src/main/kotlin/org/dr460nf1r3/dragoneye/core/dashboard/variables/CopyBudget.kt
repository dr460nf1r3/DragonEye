package org.dr460nf1r3.dragoneye.core.dashboard.variables

/** The most copies that all repeats of a dashboard make together. Android needs memory for each one. */
internal const val MOST_COPIES = 1_000

/** Counts the copies of a dashboard. The first repeats get theirs, so two loads show the same copies. */
internal class CopyBudget {
    private var room = MOST_COPIES

    /** True if a repeat has more values than copies. */
    var isExceeded: Boolean = false
        private set

    fun <T> take(values: List<T>): List<T> {
        val taken = values.take(room)
        room -= taken.size
        isExceeded = isExceeded || taken.size < values.size
        return taken
    }
}
