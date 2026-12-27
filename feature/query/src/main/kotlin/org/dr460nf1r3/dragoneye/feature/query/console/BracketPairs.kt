package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.text.input.InputTransformation

private const val QUOTE = '"'
private const val BEFORE_TEXT = "=~({[, "
private const val AFTER_PAIR = ")}], \n"
private val halves = mapOf('(' to ')', '{' to '}', '[' to ']', QUOTE to QUOTE)

/** What changes directly after the cursor, which does not move. */
internal data class BracketChange(
    val added: String = "",
    val removed: Int = 0,
)

/** The change that follows if the user made [text] from [before] with the cursor now at [cursor], or null. */
internal fun bracketChange(
    before: String,
    text: String,
    cursor: Int,
): BracketChange? {
    val next = text.getOrNull(cursor)
    return when (text.length - before.length) {
        1 -> if (isInsertion(short = before, long = text, at = cursor - 1)) typed(text, cursor, next) else null
        -1 -> if (isInsertion(short = text, long = before, at = cursor)) deleted(before[cursor], next) else null
        else -> null
    }
}

// The long text has one character more, and it is at this place.
private fun isInsertion(
    short: String,
    long: String,
    at: Int,
): Boolean = at in long.indices && long.removeRange(startIndex = at, endIndex = at + 1) == short

private fun typed(
    text: String,
    cursor: Int,
    next: Char?,
): BracketChange? {
    val character = text[cursor - 1]
    val other = halves[character]
    val previous = text.getOrNull(cursor - 2)
    val isStart = character != QUOTE || previous == null || previous in BEFORE_TEXT
    return when {
        character == next && character in halves.values -> BracketChange(removed = 1)
        other != null && isStart && (next == null || next in AFTER_PAIR) -> BracketChange(added = other.toString())
        else -> null
    }
}

private fun deleted(
    character: Char,
    next: Char?,
): BracketChange? = if (next != null && halves[character] == next) BracketChange(removed = 1) else null

/**
 * Writes the other half of a bracket or a quote. The rules of the completion come from the editor of Grafana, which
 * does the same, and they find no place in a selector that is not closed.
 */
internal val bracketPairs =
    InputTransformation {
        val cursor = selection.end
        val change =
            bracketChange(before = originalText.toString(), text = asCharSequence().toString(), cursor = cursor)
        if (change != null) {
            replace(start = cursor, end = cursor + change.removed, text = change.added)
            placeCursorBeforeCharAt(cursor)
        }
    }
