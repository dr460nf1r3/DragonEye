package org.dr460nf1r3.dragoneye.feature.logs.editor

private const val OR = '|'
private val SPECIAL = Regex("""[\\.+*?()|\[\]{}^$]""")

/**
 * The text for a regular expression that also matches the [value]. The [search] is what the user wrote to find the
 * value, so the value takes its place.
 */
internal fun alternativesWith(
    text: String,
    search: String,
    value: String,
): String {
    val before = text.removeSuffix(search).trimEnd(OR)
    val literal = value.replace(SPECIAL) { "\\${it.value}" }
    return if (before.isEmpty()) literal else "$before$OR$literal"
}

/** The part of the [text] that searches the list of values. It is empty after the user took a value from the list. */
internal fun searchIn(
    text: String,
    taken: String,
    isRegex: Boolean,
): String =
    when {
        text == taken -> ""
        isRegex -> text.substringAfterLast(OR)
        else -> text
    }
