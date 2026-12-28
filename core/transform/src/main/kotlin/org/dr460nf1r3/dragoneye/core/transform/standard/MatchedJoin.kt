package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.fields.numbers
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.transform.checkSize
import org.dr460nf1r3.dragoneye.core.transform.keys
import org.dr460nf1r3.dragoneye.core.transform.rowsAt
import org.dr460nf1r3.dragoneye.core.transform.stacked
import org.dr460nf1r3.dragoneye.core.transform.texts

// JavaScript reads the names of an object that are numbers up to this size first, and in their order.
private const val FIRST_KEYS = 4_294_967_295

/**
 * One row for each pair of rows with the same key, as a table of a database has it. An outer join then has the rows of
 * the first table without a partner, and those of the second one.
 *
 * Upstream compares the keys of the second table as texts to find the rows without a partner. A number or a time is
 * never equal to its text, so all rows of the second table appear once more. The app does the same.
 *
 * Ported from packages/grafana-data/src/transformations/transformers/joinDataFrames.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun matchedRows(
    keys: List<Column>,
    columns: Int,
    isOuter: Boolean,
): JoinedRows {
    val start = JoinedRows(key = keys.first(), sources = listOf(IntArray(keys.first().size) { it }))
    return keys.drop(1).fold(start) { left, right ->
        val pairs = pairsOf(left = left.key, right = right, columns = columns, isOuter = isOuter)
        val rowsOfKey =
            IntArray(pairs.left.size) { if (pairs.left[it] >= 0) pairs.left[it] else left.key.size + pairs.right[it] }
        JoinedRows(
            key = stacked(listOf(left.key, right)).rowsAt(rowsOfKey),
            sources = left.sources.map { sources -> pairs.left.through(sources) } + pairs.right,
        )
    }
}

private fun IntArray.through(sources: IntArray) = IntArray(size) { sources.getOrElse(this[it]) { -1 } }

private data class Pairs(
    val left: IntArray,
    val right: IntArray,
)

private fun pairsOf(
    left: Column,
    right: Column,
    columns: Int,
    isOuter: Boolean,
): Pairs {
    val isText = left is Column.Texts || right is Column.Texts
    val leftKeys = left.joinKeys(isText)
    val partners = partnersOf(right.joinKeys(isText))
    val matches = leftKeys.map { key -> key?.let(partners::get) }
    val alone = if (isOuter) matches.indices.filter { matches[it] == null } else emptyList()
    val matched = if (left is Column.Texts) leftKeys.filterNotNull().toSet() else emptySet()
    val others = if (isOuter) inObjectOrder(partners).filterKeys { it !in matched }.values.flatten() else emptyList()
    val count = matches.sumOf { it.orEmpty().size.toLong() } + alone.size + others.size
    checkSize(rows = count, columns = columns)
    val leftRows = IntArray(count.toInt()) { -1 }
    val rightRows = IntArray(count.toInt()) { -1 }
    var place = 0
    matches.forEachIndexed { row, found ->
        found.orEmpty().forEach { partner ->
            leftRows[place] = row
            rightRows[place++] = partner
        }
    }
    alone.forEach { leftRows[place++] = it }
    others.forEach { rightRows[place++] = it }
    return Pairs(left = leftRows, right = rightRows)
}

private fun Column.joinKeys(isText: Boolean): List<Any?> =
    when {
        isText -> texts()
        this is Column.Times -> numbers()
        else -> keys
    }

private fun partnersOf(keys: List<Any?>): Map<Any?, List<Int>> {
    val partners = LinkedHashMap<Any?, MutableList<Int>>()
    keys.forEachIndexed { row, key -> partners.getOrPut(key, ::mutableListOf) += row }
    return partners
}

private fun inObjectOrder(partners: Map<Any?, List<Int>>): Map<Any?, List<Int>> {
    val (first, others) = partners.entries.partition { it.key.asIndex() != null }
    return (first.sortedBy { it.key.asIndex() } + others).associate { it.toPair() }
}

private fun Any?.asIndex(): Long? {
    val number =
        when (this) {
            is Double -> toLong().takeIf { it.toDouble() == this }
            is String -> toLongOrNull()?.takeIf { it.toString() == this }
            else -> null
        }
    return number?.takeIf { it in 0..<FIRST_KEYS }
}
