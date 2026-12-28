package org.dr460nf1r3.dragoneye.core.model

private const val CUT = "…"
private const val LINE_LIMIT = 100
private const val ISOLATE = '\u2068'
private const val END_OF_ISOLATE = '\u2069'
private const val NOTHING_VISIBLE = "\uFFFD"
private val RIGHT_TO_LEFT =
    setOf(Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC)

/**
 * A name or a tag from a server, for a sentence or a row of the app. It is one short line and cannot change the order
 * of the text around it. A name without a visible sign has a mark in its place.
 */
public fun serverLine(text: String): String {
    val line =
        limited(text, LINE_LIMIT)
            .lineSequence()
            .map(::withoutHidden)
            .joinToString(" ")
            .replace(oldChar = '\t', newChar = ' ')
    return when {
        line.isBlank() -> NOTHING_VISIBLE
        line.any { Character.getDirectionality(it) in RIGHT_TO_LEFT } -> "$ISOLATE$line$END_OF_ISOLATE"
        else -> line
    }
}

/** A text of several lines from a server, with at most [limit] characters. */
public fun serverText(
    text: String,
    limit: Int,
): String = limited(text, limit).lineSequence().joinToString("\n", transform = ::withoutHidden)

/** The first [limit] characters, with a mark if something is missing. */
public fun limited(
    text: String,
    limit: Int,
): String {
    if (text.length <= limit) return text
    val start = text.take(limit - CUT.length)
    return (if (start.last().isHighSurrogate()) start.dropLast(1) else start) + CUT
}

private fun withoutHidden(line: String): String = line.replace(HIDDEN_SIGN, "")
