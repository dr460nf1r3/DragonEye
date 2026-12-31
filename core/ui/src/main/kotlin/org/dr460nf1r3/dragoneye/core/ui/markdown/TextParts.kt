package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.ui.text.AnnotatedString

// Each cell and each item is a text of its own, and one layout on the main thread has all of them. The limits are for
// the whole text, because it can have many tables and lists.
private const val MOST_CELLS = 600
private const val MOST_ITEMS = 300
private const val MOST_COLUMNS = 20
private const val DEEPEST_ITEM = 4
private val DIVIDER = Regex("""^[ \t]*(?:-{3,}|\*{3,}|_{3,})[ \t]*$""")

/** The [blocks] with their marks. A list or a table above the limit is followed by the number of its missing parts. */
internal fun textParts(blocks: List<MarkdownBlock>): List<TextPart> {
    var cells = MOST_CELLS
    var items = MOST_ITEMS
    return blocks.flatMap { block ->
        when (block) {
            is MarkdownBlock.Heading -> {
                listOf(TextPart.Heading(markedText(block.text)))
            }

            is MarkdownBlock.Paragraph -> {
                listOfNotNull(block.toPart())
            }

            is MarkdownBlock.Listing -> {
                block.toParts(items).also { items -= block.items.size.coerceAtMost(items) }
            }

            is MarkdownBlock.Code -> {
                listOf(TextPart.Code(block.code, block.isClosed))
            }

            is MarkdownBlock.Table -> {
                block.toParts(cells).also { parts ->
                    cells -= parts.filterIsInstance<TextPart.Table>().sumOf { it.header.size * (it.rows.size + 1) }
                }
            }
        }
    }
}

private val MarkdownBlock.Code.code: CodeText
    get() = CodeText(text = lines.joinToString("\n"), language = language)

/** Nothing if the [count] is not above zero. */
internal fun missingOf(
    what: TextPart.Missing.What,
    count: Int,
): List<TextPart> = if (count > 0) listOf(TextPart.Missing(what, count)) else emptyList()

private fun MarkdownBlock.Paragraph.toPart(): TextPart? {
    val shown = lines.filterNot(DIVIDER::matches)
    return if (shown.isEmpty()) null else TextPart.Paragraph(markedText(shown.joinToString("\n") { it.trim() }))
}

private fun MarkdownBlock.Listing.toParts(room: Int): List<TextPart> {
    val shown =
        items.take(room).map { TextPart.Item(markedText(it.text), it.depth.coerceAtMost(DEEPEST_ITEM), it.number) }
    val listing = if (shown.isEmpty()) emptyList() else listOf(TextPart.Listing(shown))
    return listing + missingOf(TextPart.Missing.What.ITEMS, items.size - shown.size)
}

private fun MarkdownBlock.Table.toParts(room: Int): List<TextPart> {
    val all = maxOf(a = header.size, b = rows.maxOfOrNull { it.size } ?: 0)
    val columns = all.coerceAtMost(MOST_COLUMNS)
    val lines = room / columns
    if (lines == 0) return missingOf(TextPart.Missing.What.ROWS, rows.size + 1)
    val shown = rows.take(lines - 1).map { it.toCells(columns) }
    return listOf(TextPart.Table(header.toCells(columns), shown)) +
        missingOf(TextPart.Missing.What.ROWS, rows.size - shown.size) +
        missingOf(TextPart.Missing.What.COLUMNS, all - columns)
}

private fun List<String>.toCells(columns: Int): List<AnnotatedString> =
    List(columns) { index -> markedText(getOrElse(index) { "" }) }
