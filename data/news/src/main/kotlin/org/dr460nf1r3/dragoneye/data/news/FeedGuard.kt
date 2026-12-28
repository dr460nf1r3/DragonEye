package org.dr460nf1r3.dragoneye.data.news

// A real feed names about ten extensions in its first element.
private const val MOST_VALUES = 32
private const val DECLARATION = "<?xml"
private val SIGNS = charArrayOf('>', '"', '\'')

/**
 * Examines the [text] before the parser gets it. A document type has no use in a feed, and the parser would let its
 * entities grow. The parser copies all attributes of a tag for each fourth of them, so a tag can only have some.
 *
 * Each part ends here where it ends for the parser. Otherwise a feed could hide a part.
 */
internal fun isHarmless(text: String): Boolean {
    var place = text.indexOf('<')
    while (place >= 0) {
        val end = endOfPart(text, place)
        if (end < 0) return false
        place = text.indexOf('<', end)
    }
    return true
}

// Negative for a part that is not permitted or has no end.
private fun endOfPart(
    text: String,
    place: Int,
): Int =
    when {
        text.startsWith("<!--", place) -> text.indexOf("-->", place + "<!--".length)
        text.startsWith("<![CDATA[", place) -> text.indexOf("]]>", place)
        text.startsWith("<!", place) -> -1
        text.startsWith(DECLARATION, place) -> endOfDeclaration(text, place)
        text.startsWith("<?", place) -> text.indexOf("?>", place)
        else -> endOfTag(text, place)
    }

// The parser reads the declaration like a tag, and other instructions up to the first end.
private fun endOfDeclaration(
    text: String,
    place: Int,
): Int {
    val end = endOfTag(text, place)
    return if (text.indexOf("?>", place) == end - 1) end else -1
}

private fun endOfTag(
    text: String,
    place: Int,
): Int {
    var values = 0
    var next = text.indexOfAny(SIGNS, place)
    while (next >= 0 && text[next] != '>') {
        val close = text.indexOf(text[next], next + 1)
        values += 1
        if (close < 0 || values > MOST_VALUES) return -1
        next = text.indexOfAny(SIGNS, close + 1)
    }
    return next
}
