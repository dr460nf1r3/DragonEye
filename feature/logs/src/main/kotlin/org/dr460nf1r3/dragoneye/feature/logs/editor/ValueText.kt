package org.dr460nf1r3.dragoneye.feature.logs.editor

private const val OR = '|'
private val SPECIAL = Regex("""[\\.+*?()|\[\]\{\}^$]""")

/**
 * The text for a regular expression that also matches the [value]. The last alternative is what the user wrote to find
 * the value, so the value takes its place, unless the user [taken] it from the list as well.
 */
internal fun alternativesWith(
    text: String,
    taken: String,
    value: String,
): String {
    val all = alternativesOf(text)
    val kept = if (text.isNotEmpty() && text == taken) all else all.dropLast(1)
    return (kept + value.replace(SPECIAL) { "\\${it.value}" }).joinToString("$OR")
}

/** The part of the [text] that searches the list of values. It is empty after the user took a value from the list. */
internal fun searchIn(
    text: String,
    taken: String,
    isRegex: Boolean,
): String =
    when {
        text == taken -> ""
        isRegex -> alternativesOf(text).last()
        else -> text
    }

// An alternative can have the sign after a backslash, in a group or in a set of characters.
private fun alternativesOf(text: String): List<String> {
    val ends = mutableListOf<Int>()
    var groups = 0
    var isSet = false
    var index = 0
    while (index < text.length) {
        when (text[index]) {
            '\\' -> index++
            '[' -> isSet = true
            ']' -> isSet = false
            '(' -> if (!isSet) groups++
            ')' -> if (!isSet) groups--
            OR -> if (!isSet && groups <= 0) ends += index
        }
        index++
    }
    return (listOf(-1) + ends).zip(ends + text.length) { start, end ->
        text.substring(startIndex = start + 1, endIndex = end)
    }
}
