package org.dr460nf1r3.dragoneye.core.logview

/** Each part is one element of a lazy list. The layout of a whole line with a megabyte would stop the app. */
internal const val PART_LENGTH = 2_000

private const val SEARCHED = 200
private val BREAKS = charArrayOf('\n', ' ', ',')

/** The whole [text] in parts of at most [PART_LENGTH] characters, cut behind a space or a comma if one is near. */
internal fun partsOf(text: String): List<String> =
    buildList {
        var start = 0
        while (text.length - start > PART_LENGTH) {
            val end = text.cutBefore(start + PART_LENGTH)
            add(text.substring(startIndex = start, endIndex = end))
            start = end
        }
        add(text.substring(start))
    }

private fun String.cutBefore(limit: Int): Int {
    val near = substring(startIndex = limit - SEARCHED, endIndex = limit).lastIndexOfAny(BREAKS)
    return when {
        near >= 0 -> limit - SEARCHED + near + 1
        this[limit - 1].isHighSurrogate() -> limit - 1
        else -> limit
    }
}
