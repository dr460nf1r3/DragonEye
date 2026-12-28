package org.dr460nf1r3.dragoneye.core.logview

import org.dr460nf1r3.dragoneye.core.model.limited
import org.dr460nf1r3.dragoneye.core.model.visibleText

internal const val SHOWN_CHARACTERS = 1_000
private const val READ_CHARACTERS = 5 * SHOWN_CHARACTERS
private const val ELLIPSIS = "…"
private val LINE_BREAK = Regex("\r\n|\n|\r")

/** The start of a line. The detail has all of it. */
internal fun shownText(
    text: String,
    isWrapped: Boolean,
): String {
    val start = shownStart(text)
    return if (isWrapped) start else start.replace(LINE_BREAK, " ")
}

/** The visible start of a text of a server, because the layout of a text with a megabyte would stop the app. */
internal fun shownStart(text: String): String =
    limited(visibleText(limited(text, READ_CHARACTERS)), SHOWN_CHARACTERS + ELLIPSIS.length)
