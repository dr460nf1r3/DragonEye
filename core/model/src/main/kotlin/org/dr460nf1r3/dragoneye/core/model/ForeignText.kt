package org.dr460nf1r3.dragoneye.core.model

// More than any row or notice shows.
private const val LONGEST_TEXT = 500

// A half of a character is no text, and a parser can make one from a wrong number.
private val SPACE = Regex("""[\p{Cc}\p{Cs}\p{Z}]+""")

/**
 * A [text] of a server that is not in the stack, as one line of at most [longest] characters. It has no control
 * character and no [HIDDEN_SIGN], so it can neither hide nor reverse a part.
 */
public fun foreignText(
    text: String,
    longest: Int = LONGEST_TEXT,
): String {
    val line = text.replace(SPACE, " ").replace(HIDDEN_SIGN, "").trim()
    return limited(line, longest)
}
