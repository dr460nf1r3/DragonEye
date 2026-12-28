package org.dr460nf1r3.dragoneye.core.dashboard.regex

import org.dr460nf1r3.dragoneye.core.dashboard.regex.PatternNode.Times

private val COUNTED = Regex("""\{([0-9]+)(,([0-9]*))?\}""")

/** How often the part before the cursor can come. Null if there is no quantifier. */
internal fun PatternCursor.times(): Times? {
    val counted = skip(COUNTED)?.groupValues
    val (min, max) =
        when {
            counted != null -> counted.toLimits()
            skip("*") -> 0 to Int.MAX_VALUE
            skip("+") -> 1 to Int.MAX_VALUE
            skip("?") -> 0 to 1
            else -> return null
        }
    if (min > max) throw PatternProblem()
    return Times(min = min, max = max, isGreedy = !skip("?"))
}

private fun List<String>.toLimits(): Pair<Int, Int> {
    val (_, min, end, max) = this
    return min.toTimes() to if (end == ",") Int.MAX_VALUE else max.ifEmpty { min }.toTimes()
}

private fun String.toTimes(): Int = toIntOrNull() ?: Int.MAX_VALUE
