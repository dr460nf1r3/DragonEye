package org.dr460nf1r3.dragoneye.core.ui.markdown

private const val FENCE = "```"
private const val INDENT = 2
private const val DEEPEST_HEADING = 6

// Each part takes all that it can get and gives nothing back, so the time only grows with the length of the line.
private val BULLET = Regex("""^([ \t]*+)[-*+][ \t]++(.*)$""")
private val NUMBERED = Regex("""^([ \t]*+)([0-9]++)[.)][ \t]++(.*)$""")

/** A part of a text in Markdown that is above or below the others. */
public sealed interface MarkdownBlock {
    public data class Heading(
        val level: Int,
        val text: String,
    ) : MarkdownBlock

    public data class Paragraph(
        val lines: List<String>,
    ) : MarkdownBlock

    public data class Listing(
        val items: List<Item>,
    ) : MarkdownBlock

    public data class Code(
        val lines: List<String>,
        /** The word after the first marks, for example `promql`. Empty without one. */
        val language: String,
        /** False if the text ends in the code. */
        val isClosed: Boolean,
    ) : MarkdownBlock

    public data class Table(
        val header: List<String>,
        val rows: List<List<String>>,
        /** The lines as they are in the text. */
        val source: List<String>,
    ) : MarkdownBlock

    public data class Item(
        val text: String,
        /** Zero for an item that is in no other one. */
        val depth: Int,
        /** Null for a bullet. */
        val number: String?,
    )
}

public fun markdownBlocks(lines: List<String>): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    var index = 0
    while (index < lines.size) {
        val rest = lines.subList(fromIndex = index, toIndex = lines.size)
        val block = codeOf(rest) ?: headingOf(rest.first()) ?: listingOf(rest) ?: tableOf(rest) ?: paragraphOf(rest)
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
        is MarkdownBlock.Listing -> items.size
        is MarkdownBlock.Code -> lines.size + 2
        is MarkdownBlock.Table -> source.size
    }

private fun codeOf(lines: List<String>): MarkdownBlock? {
    if (!lines.first().isFence()) return null
    val code =
        lines
            .asSequence()
            .drop(1)
            .takeWhile { !it.isFence() }
            .toList()
    val language = lines.first().trim().trimStart('`')
    return MarkdownBlock.Code(lines = code, language = language, isClosed = code.size + 1 < lines.size)
}

private fun headingOf(line: String): MarkdownBlock? {
    val level = line.takeWhile { it == '#' }.length
    if (level !in 1..DEEPEST_HEADING || line.getOrNull(level)?.isSpace() != true) return null
    val text = line.drop(level).trimEnd { it.isSpace() }.trimEnd('#')
    return MarkdownBlock.Heading(level, text.trim { it.isSpace() })
}

internal fun Char.isSpace(): Boolean = this == ' ' || this == '\t'

private fun listingOf(lines: List<String>): MarkdownBlock? {
    val items =
        lines
            .asSequence()
            .map(::itemOf)
            .takeWhile { it != null }
            .filterNotNull()
            .toList()
    return if (items.isEmpty()) null else MarkdownBlock.Listing(items)
}

private fun itemOf(line: String): MarkdownBlock.Item? =
    BULLET.find(line)?.run {
        val (space, text) = destructured
        MarkdownBlock.Item(text = text, depth = space.depth(), number = null)
    } ?: NUMBERED.find(line)?.run {
        val (space, number, text) = destructured
        MarkdownBlock.Item(text = text, depth = space.depth(), number = number)
    }

private fun String.depth(): Int = (length + count { it == '\t' }) / INDENT

private fun paragraphOf(lines: List<String>): MarkdownBlock? {
    val length =
        lines.indices
            .asSequence()
            .takeWhile { index -> lines[index].isNotBlank() && !lines[index].startsBlock() }
            .takeWhile { index -> !startsTable(lines.subList(fromIndex = index, toIndex = lines.size)) }
            .count()
    return if (length == 0) null else MarkdownBlock.Paragraph(lines.take(length))
}

private fun String.startsBlock(): Boolean =
    isFence() || headingOf(this) != null || listOf(BULLET, NUMBERED).any { it.containsMatchIn(this) }

internal fun String.isFence(): Boolean = trimStart().startsWith(FENCE)
