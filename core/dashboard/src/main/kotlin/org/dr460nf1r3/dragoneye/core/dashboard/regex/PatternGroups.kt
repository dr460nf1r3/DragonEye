package org.dr460nf1r3.dragoneye.core.dashboard.regex

// What ECMAScript permits in an identifier.
private val NAME = Regex("""[\p{L}\p{Nl}\x24_][\p{L}\p{Nl}\p{Mn}\p{Mc}\p{Nd}\p{Pc}\x24\u200c\u200d]*""")

private const val NAME_SIGN = "?<"

// After them, a parenthesis is a look-behind.
private val LOOK_SIGNS = setOf('=', '!')

/** The groups of a pattern. A sign after a backslash can have another meaning, which depends on the number of them. */
internal data class PatternGroups(
    val count: Int,
    /** The number of each group that has a name. */
    val names: Map<String, Int>,
)

internal fun groupsOf(pattern: String): PatternGroups {
    val starts = startsOfGroups(pattern)
    val names = LinkedHashMap<String, Int>()
    starts.forEachIndexed { index, start ->
        val name = if (pattern[start] == '?') pattern.nameFrom(start + NAME_SIGN.length) else null
        if (name != null && names.put(name, index + 1) != null) throw PatternProblem()
    }
    return PatternGroups(starts.size, names)
}

// The places after the parentheses. An escaped sign and a set can have a parenthesis that starts no group.
private fun startsOfGroups(pattern: String): List<Int> {
    val starts = mutableListOf<Int>()
    var isInSet = false
    var position = 0
    while (position < pattern.length) {
        when (pattern[position++]) {
            '\\' -> position++
            '[' -> isInSet = true
            ']' -> isInSet = false
            '(' -> if (!isInSet && pattern.isGroupAt(position)) starts += position
        }
    }
    return starts
}

private fun String.isGroupAt(position: Int): Boolean =
    if (startsWith(NAME_SIGN, position)) {
        getOrNull(position + NAME_SIGN.length) !in LOOK_SIGNS
    } else {
        position < length && this[position] != '?'
    }

/** The name from [start] to the next `>`. */
internal fun String.nameFrom(start: Int): String {
    val end = indexOf('>', start)
    val name = if (end < 0) "" else substring(start..<end)
    return if (NAME.matches(name)) name else throw PatternProblem()
}
