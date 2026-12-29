package org.dr460nf1r3.dragoneye.core.transform.standard

/** The rows of a merge by their values. A value that is not [required] can be missing in a row and fit all others. */
internal class RowIndex(
    private val required: List<Boolean>,
) {
    private val rows = HashMap<List<Any?>, MutableList<Int>>()
    private val gaps = LinkedHashSet<List<Boolean>>()

    fun add(
        values: List<Any?>,
        added: List<Int>,
    ) {
        gaps += values.mapIndexed { place, value -> value == null && !required[place] }
        val found = rows[values]
        if (found == null) rows[values] = added.toMutableList() else found += added
    }

    /** Whether there is a row with exactly these [values]. NaN is not equal to NaN. */
    operator fun contains(values: List<Any?>): Boolean = values in rows && values.none(::isNaN)

    /** Removes the rows that fit the [values] and have gaps in their place. */
    fun take(values: List<Any?>): List<Int> =
        gaps
            .asSequence()
            .mapNotNull { gap -> values.withGaps(gap) }
            .filter { it != values }
            .mapNotNull(rows::remove)
            .flatten()
            .toList()

    private fun List<Any?>.withGaps(gap: List<Boolean>): List<Any?>? {
        val isUnequal = indices.any { !gap[it] && (isNaN(this[it]) || isOptionalGap(it)) }
        return if (isUnequal) null else mapIndexed { place, value -> value.takeUnless { gap[place] } }
    }

    private fun List<Any?>.isOptionalGap(place: Int) = this[place] == null && !required[place]

    private fun isNaN(value: Any?) = value is Double && value.isNaN()
}
