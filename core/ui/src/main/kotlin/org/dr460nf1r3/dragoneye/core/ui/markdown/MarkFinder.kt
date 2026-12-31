package org.dr460nf1r3.dragoneye.core.ui.markdown

private const val SPACES = " \t"
private const val LINE_ENDS = "\n\r\u0085\u2028\u2029"
private const val NAME_LINE = '_'
private const val LABEL_END = "]("

/** Finds the next mark of one kind. A call never has a lower start than the one before. */
internal fun interface MarkFinder {
    fun next(start: Int): MarkdownMark?
}

internal fun codeFinder(text: String): MarkFinder {
    val signs = PlaceFinder(text) { text[it] == '`' }
    return finderOf(signs) { start ->
        markOf(kind = MarkdownMark.Kind.CODE, source = text, content = start + 1 until signs.next(start + 1))
    }
}

internal fun linkFinder(text: String): MarkFinder {
    val labelEnds = PlaceFinder(text) { text[it] == ']' }
    val addressEnds = PlaceFinder(text) { text[it] == ')' || text[it] in SPACES }
    return finderOf(PlaceFinder(text) { text[it] == '[' }) { start ->
        val label = start + 1 until labelEnds.next(start + 1)
        val address = label.last + 1 + LABEL_END.length
        if (label.isEmpty() || !text.startsWith(LABEL_END, label.last + 1)) {
            null
        } else {
            linkOf(source = text, label = label, address = address until addressEnds.next(address))
        }
    }
}

/**
 * The text between two [sign]s starts and ends without a space and is in one line. An underscore inside a name is not a
 * mark.
 */
internal fun emphasisFinder(
    text: String,
    kind: MarkdownMark.Kind,
    sign: String,
): MarkFinder {
    val isInName = { place: Int -> sign.first() == NAME_LINE && text.hasNameAt(place) }
    val isStart = { place: Int ->
        text.startsWith(sign, place) && text.getOrElse(place + sign.length) { ' ' } !in SPACES &&
            !isInName(text.placeBefore(place))
    }
    val isEnd = { place: Int ->
        text.startsWith(sign, place) && text.getOrElse(place - 1) { ' ' } !in SPACES && !isInName(place + sign.length)
    }
    val ends = PlaceFinder(text, isEnd)
    val lineEnds = PlaceFinder(text) { text[it] in LINE_ENDS }
    return finderOf(PlaceFinder(text, isStart)) { start ->
        val first = start + sign.length
        val second = first + Character.charCount(text.codePointAt(first))
        val end = ends.next(second + 1)
        val isLong = end < text.length && lineEnds.next(second) >= end - 1
        when {
            isEnd(second) -> markOf(kind = kind, source = text, content = first until second, sign = sign)
            isLong -> markOf(kind = kind, source = text, content = first until end, sign = sign)
            else -> null
        }
    }
}

private fun finderOf(
    starts: PlaceFinder,
    markAt: (Int) -> MarkdownMark?,
) = MarkFinder { from ->
    generateSequence(starts.next(from)) { starts.next(it + 1) }
        .takeWhile { it < starts.end }
        .firstNotNullOfOrNull(markAt)
}

// Null without a content, or if the end is the one of the text.
private fun markOf(
    kind: MarkdownMark.Kind,
    source: String,
    content: IntRange,
    sign: String = "`",
): MarkdownMark? =
    if (content.isEmpty() || content.last == source.lastIndex) {
        null
    } else {
        MarkdownMark(
            kind = kind,
            start = content.first - sign.length,
            end = content.last + 1 + sign.length,
            text = source.substring(content),
        )
    }

private fun linkOf(
    source: String,
    label: IntRange,
    address: IntRange,
): MarkdownMark? =
    if (address.isEmpty() || source.getOrNull(address.last + 1) != ')') {
        null
    } else {
        MarkdownMark(
            kind = MarkdownMark.Kind.LINK,
            start = label.first - 1,
            end = address.last + 2,
            text = source.substring(label),
            address = source.substring(address),
        )
    }

private fun String.placeBefore(place: Int): Int =
    if (place > 0) place - Character.charCount(codePointBefore(place)) else -1

private fun String.hasNameAt(place: Int): Boolean =
    place in indices &&
        codePointAt(place).let { sign ->
            sign == NAME_LINE.code || Character.isLetter(sign) || Character.getType(sign).toByte() in NUMBERS
        }

private val NUMBERS = setOf(Character.DECIMAL_DIGIT_NUMBER, Character.LETTER_NUMBER, Character.OTHER_NUMBER)
