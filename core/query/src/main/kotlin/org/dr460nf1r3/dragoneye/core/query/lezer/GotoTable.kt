package org.dr460nf1r3.dragoneye.core.query.lezer

/**
 * The state after a reduction. The first number is the number of terms, then each term has a place in the table. There
 * it has groups of the next state and the states before it, and the last group also has the most probable next state.
 * Ported from `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT).
 */
internal class GotoTable(
    private val table: IntArray,
) {
    /** The state after a reduction to [term]. Null if there is none, or the most probable one if [isLoose]. */
    fun find(
        state: Int,
        term: Int,
        isLoose: Boolean,
    ): Int? {
        val groups = groupsOf(term)
        val group = groups.firstOrNull { it.hasSource(state) } ?: groups.lastOrNull()?.takeIf { isLoose }
        return group?.next
    }

    private fun groupsOf(term: Int): Sequence<Group> {
        val first = if (term < table[0]) Group(table[term + 1]) else null
        return generateSequence(first) { group -> if (group.isLast) null else Group(group.end) }
    }

    private inner class Group(
        start: Int,
    ) {
        private val sources = start + 2 until start + 2 + (table[start] shr 1)
        val isLast = table[start] and 1 != 0
        val next = table[start + 1]
        val end = sources.last + 1

        fun hasSource(state: Int) = sources.any { table[it] == state }
    }
}
