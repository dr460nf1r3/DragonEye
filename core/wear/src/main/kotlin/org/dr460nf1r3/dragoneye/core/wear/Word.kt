package org.dr460nf1r3.dragoneye.core.wear

/** The [parts] of a text that belong together, although it has a space between them. */
internal class Word(
    val parts: List<String>,
) {
    val isSpaced: Boolean get() = parts.size > 1
}

/** Single letters are one word, and so are two names with a lonely dot between them. */
internal fun wordsOf(text: String): List<Word> {
    val words = mutableListOf<MutableList<String>>()
    text.split(' ').forEach { part ->
        val word = words.lastOrNull()?.takeIf { it.last().isOneWordWith(part) }
        if (word == null) words += mutableListOf(part) else word += part
    }
    return words.map(::Word)
}

private fun String.isOneWordWith(next: String): Boolean {
    val isDotBetween = this == "." || next == "."
    return isDotBetween || listOf(this, next).all { it.isSingleLetter() }
}

private fun String.isSingleLetter(): Boolean = readable().count { it.isLetterOrDigit() } <= 1
