package org.dr460nf1r3.dragoneye.core.ui.markdown

private val CELL_BORDER = Regex("""(?<!\\)\|""")

internal fun tableOf(lines: List<String>): MarkdownBlock? {
    if (!startsTable(lines)) return null
    val source = lines.asSequence().takeWhile { '|' in it }.toList()
    return MarkdownBlock.Table(
        header = cellsOf(source.first()),
        rows = source.drop(2).map(::cellsOf),
        source = source,
    )
}

internal fun startsTable(lines: List<String>): Boolean =
    lines.size > 1 && lines.take(2).all { '|' in it } && isBelowNames(lines[1])

private fun isBelowNames(line: String): Boolean =
    line
        .trim { it.isSpace() }
        .removePrefix("|")
        .removeSuffix("|")
        .split('|')
        .map { cell -> cell.trim { it.isSpace() }.removePrefix(":").removeSuffix(":") }
        .all { dashes -> dashes.isNotEmpty() && dashes.all { it == '-' } }

private fun cellsOf(line: String): List<String> =
    line
        .trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split(CELL_BORDER)
        .map { it.trim().replace(oldValue = "\\|", newValue = "|") }
