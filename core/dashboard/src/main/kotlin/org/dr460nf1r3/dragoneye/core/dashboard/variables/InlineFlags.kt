package org.dr460nf1r3.dragoneye.core.dashboard.variables

private const val CLEAR = '-'

// The order that [DashboardRegex.parse] reads.
private const val FLAGS = "ims"
private val INLINE_FLAGS = Regex("""\(\?([$FLAGS-]+)\)""")

/**
 * The [pattern] of a condition for [DashboardRegex.parse], with its flags as `(?i)` behind the last slash.
 *
 * Ported from parseFlags in packages/grafana-data/src/text/text.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun slashedPattern(pattern: String): String {
    val flags = mutableSetOf<Char>()
    val cleaned =
        INLINE_FLAGS.replace(pattern) { match ->
            val group = match.groupValues.last()
            group.forEachIndexed { index, flag ->
                val isCleared = group.startsWith(CLEAR) || group.getOrNull(index - 1) == CLEAR
                if (isCleared) flags -= flag else flags += flag
            }
            ""
        }
    return "/$cleaned/" + FLAGS.filter { it in flags }
}
