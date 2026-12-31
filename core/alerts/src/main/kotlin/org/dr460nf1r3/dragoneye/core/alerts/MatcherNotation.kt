package org.dr460nf1r3.dragoneye.core.alerts

private const val QUOTE = '"'
private const val NEW_LINE = """\n"""

// Alertmanager only ignores the white space of ASCII.
private const val SPACE = """[ \t\n\f\r]*"""
private val NOTATION = Regex("""$SPACE([^=!~" \t\n\f\r]+)$SPACE(=~|!~|!=|=)$SPACE(.*?)$SPACE""")
private val ESCAPED = Regex("""\\(.)""")

/** Reads the notation of Alertmanager, in which the quotes are optional. Null if it is not a valid matcher. */
public fun String.toLabelMatcher(): LabelMatcher? {
    val (name, symbol, text) = NOTATION.matchEntire(this)?.destructured ?: return null
    val operation = LabelMatcher.Operation.entries.find { it.symbol == symbol }
    val value = text.withoutQuotes()
    return if (operation == null || value == null) null else LabelMatcher(name, value, operation).takeIf { it.isValid }
}

private fun String.withoutQuotes(): String? =
    if (startsWith(QUOTE) || endsWith(QUOTE)) {
        inQuotes()?.replace(ESCAPED) { escape -> if (escape.value == NEW_LINE) "\n" else escape.value.drop(1) }
    } else {
        this
    }

// A regular expression for the whole text would use the call stack for each character.
private fun String.inQuotes(): String? {
    val inside = removeSurrounding(QUOTE.toString())
    val isQuoted = inside.length == length - 2
    return inside.takeIf { isQuoted && it.replace(ESCAPED, "").none { sign -> sign == QUOTE || sign == '\\' } }
}
