package org.dr460nf1r3.dragoneye.core.dashboard.regex

// An escaped sign and a set can have a parenthesis that starts no group.
private val START = Regex("""\\[\s\S]|\[(?:\\[\s\S]|[^\]\\])*+|(\((?!\?))|(\(\?<(?![=!]))""")

// What ECMAScript permits in an identifier.
private val NAME = Regex("""[\p{L}\p{Nl}\x24_][\p{L}\p{Nl}\p{Mn}\p{Mc}\p{Nd}\p{Pc}\x24\u200c\u200d]*""")

/** The groups of a pattern. A sign after a backslash can have another meaning, which depends on the number of them. */
internal data class PatternGroups(
    val count: Int,
    /** The number of each group that has a name. */
    val names: Map<String, Int>,
)

internal fun groupsOf(pattern: String): PatternGroups {
    val starts = START.findAll(pattern).filter { it.groups[1] != null || it.groups[2] != null }.toList()
    val names = LinkedHashMap<String, Int>()
    starts.forEachIndexed { index, start ->
        val name = start.groups[2]?.let { pattern.nameFrom(start.range.last + 1) }
        if (name != null && names.put(name, index + 1) != null) throw PatternProblem()
    }
    return PatternGroups(starts.size, names)
}

/** The name from [start] to the next `>`. */
internal fun String.nameFrom(start: Int): String {
    val name = drop(start).substringBefore('>', missingDelimiterValue = "")
    return if (NAME.matches(name)) name else throw PatternProblem()
}
