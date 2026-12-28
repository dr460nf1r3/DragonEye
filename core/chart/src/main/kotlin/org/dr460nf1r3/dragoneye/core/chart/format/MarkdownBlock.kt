package org.dr460nf1r3.dragoneye.core.chart.format

private const val FENCE = "```"
private val HEADING = Regex("""^(#{1,6})[ \t]+(.*?)[ \t]*#*[ \t]*$""")
private val BULLET = Regex("""^[ \t]*[-*+][ \t]+(.*)$""")
private val NUMBERED = Regex("""^[ \t]*([0-9]+)[.)][ \t]+(.*)$""")

/** A part of a text in Markdown that is above or below the others. */
internal sealed interface MarkdownBlock {
    data class Heading(
        val level: Int,
        val text: String,
    ) : MarkdownBlock

    data class Paragraph(
        val lines: List<String>,
    ) : MarkdownBlock

    data class Bullets(
        val items: List<String>,
    ) : MarkdownBlock

    data class Code(
        val lines: List<String>,
    ) : MarkdownBlock
}

internal fun markdownBlocks(lines: List<String>): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    var index = 0
    while (index < lines.size) {
        val rest = lines.subList(fromIndex = index, toIndex = lines.size)
        val block = codeOf(rest) ?: headingOf(rest) ?: bulletsOf(rest) ?: numberedOf(rest) ?: paragraphOf(rest)
        block?.let { blocks += it }
        index += block?.length() ?: 1
    }
    return blocks
}

// The lines of the source that the block takes. A block of code has a line above and below it.
private fun MarkdownBlock.length(): Int =
    when (this) {
        is MarkdownBlock.Heading -> 1
        is MarkdownBlock.Paragraph -> lines.size
        is MarkdownBlock.Bullets -> items.size
        is MarkdownBlock.Code -> lines.size + 2
    }

private fun codeOf(lines: List<String>): MarkdownBlock? =
    if (lines.first().trimStart().startsWith(FENCE)) {
        MarkdownBlock.Code(lines.drop(1).takeWhile { !it.trimStart().startsWith(FENCE) })
    } else {
        null
    }

private fun headingOf(lines: List<String>): MarkdownBlock? =
    HEADING.find(lines.first())?.run {
        val (marks, text) = destructured
        MarkdownBlock.Heading(marks.length, text)
    }

private fun bulletsOf(lines: List<String>): MarkdownBlock? {
    val items = lines.map { line -> BULLET.find(line)?.run { groupValues.last() } }.takeWhile { it != null }
    return if (items.isEmpty()) null else MarkdownBlock.Bullets(items.filterNotNull())
}

private fun numberedOf(lines: List<String>): MarkdownBlock? =
    NUMBERED.find(lines.first())?.run {
        val (number, text) = destructured
        MarkdownBlock.Paragraph(listOf("$number. $text"))
    }

private fun paragraphOf(lines: List<String>): MarkdownBlock? {
    val text = lines.takeWhile { it.isNotBlank() && !it.startsBlock() }
    return if (text.isEmpty()) null else MarkdownBlock.Paragraph(text)
}

private fun String.startsBlock(): Boolean =
    trimStart().startsWith(FENCE) || listOf(HEADING, BULLET, NUMBERED).any { it.containsMatchIn(this) }
