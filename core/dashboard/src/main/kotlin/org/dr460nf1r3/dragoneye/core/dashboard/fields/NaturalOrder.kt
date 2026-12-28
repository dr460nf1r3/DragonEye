package org.dr460nf1r3.dragoneye.core.dashboard.fields

import java.math.BigDecimal

private val DIGITS = '0'..'9'
private val PARTS = Regex("[0-9]+|[^0-9]+")

/** Compares the numbers in a text as numbers, so `sd2` is before `sd10`. Upper and lower case are the same. */
public val NATURAL_ORDER: Comparator<String> =
    Comparator { first, second ->
        val left = PARTS.findAll(first).map { it.value }.toList()
        val right = PARTS.findAll(second).map { it.value }.toList()
        left.zip(right, ::compareParts).firstOrNull { it != 0 } ?: left.size.compareTo(right.size)
    }

private fun compareParts(
    first: String,
    second: String,
): Int =
    if (first.first() in DIGITS && second.first() in DIGITS) {
        BigDecimal(first).compareTo(BigDecimal(second))
    } else {
        first.compareTo(second, ignoreCase = true)
    }
