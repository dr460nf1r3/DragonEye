package org.dr460nf1r3.dragoneye.core.model

// More than any row or notice shows.
private const val LONGEST_TEXT = 500
private const val ELLIPSIS = "…"

// They let "exe.fdp" look like another name. The joiners stay, because other scripts and emoji need them.
private val ORDER_SIGNS = Regex("""[\u061c\u200e\u200f\u202a-\u202e\u2066-\u2069\ufeff]""")

// A half of a character is no text, and a parser can make one from a wrong number.
private val SPACE = Regex("""[\s\p{Cc}\p{Cs}\p{Z}]+""")

/**
 * A [text] of a server that is not in the stack, as one line of at most [longest] characters. It has no control
 * character and no sign that changes the order of the others, so it can neither hide nor reverse a part.
 */
public fun foreignText(
    text: String,
    longest: Int = LONGEST_TEXT,
): String {
    val line = text.replace(ORDER_SIGNS, "").replace(SPACE, " ").trim()
    return if (line.length <= longest) line else line.take(longest - 1).dropHalf() + ELLIPSIS
}

private fun String.dropHalf(): String = if (last().isHighSurrogate()) dropLast(1) else this
