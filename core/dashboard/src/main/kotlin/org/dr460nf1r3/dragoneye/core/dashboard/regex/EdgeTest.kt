package org.dr460nf1r3.dragoneye.core.dashboard.regex

/** Whether a place between two signs fits, which can be the start or the end of the text. */
internal fun interface EdgeTest {
    fun accepts(
        text: String,
        position: Int,
    ): Boolean
}

internal fun startTest(isMultiline: Boolean): EdgeTest =
    EdgeTest { text, position -> if (position == 0) true else isMultiline && text[position - 1] in LINE_ENDS }

internal fun endTest(isMultiline: Boolean): EdgeTest =
    EdgeTest { text, position -> if (position == text.length) true else isMultiline && text[position] in LINE_ENDS }

/** The start or the end of a word. */
internal fun borderTest(isInverted: Boolean): EdgeTest =
    EdgeTest { text, position ->
        val isAfterWord = position > 0 && text[position - 1] in WORD_SIGNS
        val isBeforeWord = position < text.length && text[position] in WORD_SIGNS
        isAfterWord != isBeforeWord != isInverted
    }
