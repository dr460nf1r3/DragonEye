package org.dr460nf1r3.dragoneye.core.ui.markdown

private const val BOLD = "**"

// The first signs of a list, a heading or a number, or of a fence. Nobody knows yet what follows.
private val START_OF_BLOCK = Regex("""^[ \t]*(?:[-*+]|#{1,6}|[0-9]+[.)]?|`{1,2})[ \t]*$""")
private val START_OF_FENCE = Regex("""^[ \t]*`{1,2}[ \t]*$""")
private val OPEN_ITALIC = Regex("""(?<![*\p{L}\p{N}])\*[^ \t*][^*]*$""")

/**
 * The [text] whose rest has not arrived yet, so each new piece only adds to what is visible. The end of the last line
 * is left out as long as it can become something else, and an open mark ends with the line.
 */
internal fun withoutOpenMarks(text: String): String {
    val last = text.substringAfterLast('\n')
    val before = text.dropLast(last.length)
    val isInCode = before.lineSequence().count { it.isFence() } % 2 == 1
    return when {
        isInCode -> if (START_OF_FENCE.matches(last)) before.removeSuffix("\n") else text
        last.isFence() -> text
        START_OF_BLOCK.matches(last) -> before
        last.trimStart().startsWith("|") -> withoutOpenTable(text)
        last.isEmpty() -> withoutOpenTable(text)
        else -> before + withClosedMarks(last)
    }
}

// One line is no table yet, and it would be a paragraph for a moment.
private fun withoutOpenTable(text: String): String {
    val lines = text.removeSuffix("\n").lines()
    val rows = lines.takeLastWhile { it.trimStart().startsWith("|") }
    val hasNoTable = rows.size == 2 && markdownBlocks(rows).none { it is MarkdownBlock.Table }
    return if (rows.size == 1 || hasNoTable) lines.dropLast(rows.size).joinToString("\n") else text
}

private fun withClosedMarks(line: String): String {
    val start = line.trimEnd('*', '`', '_', ' ')
    if (start.count { it == '`' } % 2 == 1) return "$start`"
    val known = withoutOpenLink(start).trimEnd('*', ' ')
    val bold = if (known.split(BOLD).size % 2 == 0) known + BOLD else known
    return if (OPEN_ITALIC.containsMatchIn(known.replace(oldValue = BOLD, newValue = ""))) "$bold*" else bold
}

// The link that has its start and not its end. A text without its label can still get one.
private fun withoutOpenLink(line: String): String {
    val addressEnd = line.lastIndexOfAny(charArrayOf(')', ' ', '\t'))
    val brackets = line.indices.filter { line[it] in "[]" }
    val open =
        brackets.withIndex().firstOrNull { (index, place) ->
            line[place] == '[' && line.isOpenLink(brackets.getOrNull(index + 1), addressEnd)
        }
    val start = open?.value ?: return line
    return line.take(if (line.getOrNull(start - 1) == '!') start - 1 else start)
}

private fun String.isOpenLink(
    nextBracket: Int?,
    addressEnd: Int,
): Boolean =
    when {
        nextBracket == null -> true
        this[nextBracket] == '[' -> false
        nextBracket == lastIndex -> true
        else -> this[nextBracket + 1] == '(' && addressEnd < nextBracket
    }
