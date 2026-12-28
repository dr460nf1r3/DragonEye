package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column

/**
 * Compares two rows by their values in this column. An empty text and a missing one are at the end, and so is false.
 * Upstream does not define the place of NaN, which is behind all numbers here.
 * Ported from packages/grafana-data/src/field/fieldComparers.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun Column.rowOrder(isDescending: Boolean): Comparator<Int> {
    val ascending =
        when (this) {
            is Column.Numbers -> numberOrder(numbers(), missing = 0.0)
            is Column.Times -> numberOrder(numbers(), missing = if (startsEmpty()) Double.POSITIVE_INFINITY else 0.0)
            is Column.Texts -> textOrder(values.map { text -> text?.ifEmpty { null }?.let(::sortText) })
            is Column.Booleans -> compareBy { values[it] != true }
            is Column.Nested -> naturalOrder()
        }
    return if (isDescending) ascending.reversed() else ascending
}

internal fun Column.sortedRows(orders: List<Comparator<Int>>): IntArray =
    (0..<size).sortedWith(orders.reduce { order, next -> order.then(next) }).toIntArray()

private fun Column.Times.startsEmpty() = size == 0 || epochMilliseconds.first() == null

private fun numberOrder(
    numbers: List<Double?>,
    missing: Double,
): Comparator<Int> {
    val sizes = DoubleArray(numbers.size) { (numbers[it] ?: missing) + 0.0 }
    return Comparator { row, other -> sizes[row].compareTo(sizes[other]) }
}

private fun textOrder(texts: List<String?>): Comparator<Int> = compareBy(nullsLast()) { texts[it] }
