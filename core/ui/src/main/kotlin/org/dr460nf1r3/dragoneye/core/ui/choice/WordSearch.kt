package org.dr460nf1r3.dragoneye.core.ui.choice

private val WORD_BORDER = Regex("""[ \t\r\n]+""")

/** True if each word of the [search] is in one of these texts. The order of the words and the case do not count. */
public fun List<String>.haveWordsOf(search: String): Boolean =
    search.trim().split(WORD_BORDER).all { word -> any { it.contains(word, ignoreCase = true) } }

public fun String.hasWordsOf(search: String): Boolean = listOf(this).haveWordsOf(search)
