package org.dr460nf1r3.dragoneye.core.logs.logql

internal const val COMMENT = '#'
private const val ESCAPE = '\\'
private const val QUOTE = '"'
private const val BACKTICK = '`'

/**
 * The place of the quote or of the comment that is still open at the end of the [text], or null. The parser makes an
 * error of a string without an end and reads its words as a part of the query.
 */
internal fun openLiteral(text: String): Int? {
    var place = 0
    var open: Int? = null
    while (place < text.length && open == null) {
        when (text[place]) {
            QUOTE, BACKTICK -> literalEnd(text, place).let { end -> if (end == null) open = place else place = end }
            COMMENT -> text.indexOf('\n', place).let { end -> if (end < 0) open = place else place = end }
            else -> place++
        }
    }
    return open
}

/** The place after the string that starts at [start]. Null if it does not end in its line. */
internal fun literalEnd(
    text: String,
    start: Int,
): Int? {
    val quote = text[start]
    val ends = if (quote == QUOTE) "$QUOTE\n" else "$quote"
    var place = start + 1
    while (place < text.length && text[place] !in ends) {
        place += if (quote == QUOTE && text[place] == ESCAPE) 2 else 1
    }
    return (place + 1).takeIf { text.getOrNull(place) == quote }
}
