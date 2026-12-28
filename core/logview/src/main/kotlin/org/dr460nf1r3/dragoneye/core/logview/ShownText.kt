package org.dr460nf1r3.dragoneye.core.logview

internal const val SHOWN_CHARACTERS = 1_000
private const val ELLIPSIS = '…'
private val LINE_BREAK = Regex("\r\n|\n|\r")

/** The start of a line. The layout of a text with a megabyte would stop the list, and the detail has all of it. */
internal fun shownText(
    text: String,
    isWrapped: Boolean,
): String {
    val start = if (text.length > SHOWN_CHARACTERS) text.cutAt(SHOWN_CHARACTERS) + ELLIPSIS else text
    return if (isWrapped) start else start.replace(LINE_BREAK, " ")
}

private fun String.cutAt(length: Int): String = take(if (this[length - 1].isHighSurrogate()) length - 1 else length)
