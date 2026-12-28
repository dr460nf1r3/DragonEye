package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import java.math.BigInteger

private val DIGITS = Regex("[0-9]+")
private val PARTS = Regex("[0-9]+|[^0-9]+")
private val WITHOUT_NUMBER = BigInteger.ONE.negate()

// Compares each number in the texts by its value, so `web-2` is before `web-10`.
private val NATURAL =
    Comparator<String> { first, second ->
        val parts = partsOf(first).zip(partsOf(second)) { left, right -> compareParts(first = left, second = right) }
        parts.firstOrNull { it != 0 } ?: partsOf(first).size.compareTo(partsOf(second).size)
    }

/**
 * Sorts by the text that the user sees.
 * Ported from public/app/features/variables/query/reducer.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun List<VariableOption>.inOrder(sort: Sort): List<VariableOption> {
    val sorted =
        when (sort.order) {
            Order.NONE -> this
            Order.ALPHABETICAL -> sortedBy { it.text }
            Order.ALPHABETICAL_IGNORE_CASE -> sortedBy { it.text.lowercase() }
            Order.NUMERICAL -> sortedBy { numberIn(it.text) }
            Order.NATURAL -> sortedWith(compareBy(NATURAL) { it.text })
        }
    return if (sort.isDescending) sorted.asReversed() else sorted
}

private fun numberIn(text: String): BigInteger = DIGITS.find(text)?.run { value.toBigInteger() } ?: WITHOUT_NUMBER

private fun partsOf(text: String): List<String> = PARTS.findAll(text).map { it.value }.toList()

private fun compareParts(
    first: String,
    second: String,
): Int =
    if (DIGITS.matches(first) && DIGITS.matches(second)) {
        first.toBigInteger().compareTo(second.toBigInteger())
    } else {
        first.compareTo(second, ignoreCase = true)
    }
