package org.dr460nf1r3.dragoneye.core.logview

import org.dr460nf1r3.dragoneye.core.model.visibleStart

private val LINE_BREAK = Regex("\r\n|\n|\r")

/** The start of a line. The detail has all of it. */
internal fun shownText(
    text: String,
    isWrapped: Boolean,
): String {
    val start = visibleStart(text)
    return if (isWrapped) start else start.replace(LINE_BREAK, " ")
}
