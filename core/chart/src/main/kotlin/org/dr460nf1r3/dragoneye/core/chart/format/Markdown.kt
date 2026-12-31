package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.ui.markdown.MarkdownBlock
import org.dr460nf1r3.dragoneye.core.ui.markdown.MarkdownMark.Kind
import org.dr460nf1r3.dragoneye.core.ui.markdown.markdownBlocks
import org.dr460nf1r3.dragoneye.core.ui.markdown.replaceMarks

/**
 * The common part of Markdown as HTML: headings, paragraphs, lists, code, emphasis and links. HTML in the text stays,
 * as in Grafana. Tables and images stay as their source text.
 */
internal fun markdownToHtml(markdown: String): String =
    markdownBlocks(markdown.lines()).joinToString("") { block -> block.toHtml() }

private fun MarkdownBlock.toHtml(): String =
    when (this) {
        is MarkdownBlock.Heading -> {
            "<h$level>${inline(text)}</h$level>"
        }

        is MarkdownBlock.Paragraph -> {
            paragraph(lines)
        }

        is MarkdownBlock.Table -> {
            paragraph(source)
        }

        is MarkdownBlock.Listing -> {
            items.toHtml()
        }

        is MarkdownBlock.Code -> {
            lines.joinToString("<br>", prefix = "<p><tt>", postfix = "</tt></p>") { codeText(it) }
        }
    }

private fun paragraph(lines: List<String>): String =
    lines.joinToString("<br>", prefix = "<p>", postfix = "</p>") { inline(it.trim()) }

// The text of a panel has no numbers of its own, so an item with a number is a paragraph.
private fun List<MarkdownBlock.Item>.toHtml(): String =
    joinToString("") { item ->
        item.number?.let { "<p>$it. ${inline(item.text)}</p>" } ?: "<ul><li>${inline(item.text)}</li></ul>"
    }.replace(oldValue = "</ul><ul>", newValue = "")

// The code itself and the address of a link have no emphasis.
private fun inline(text: String): String =
    replaceMarks(text, Kind.CODE, others = ::emphasized) { "<tt>${codeText(it.text)}</tt>" }

private fun emphasized(text: String): String =
    replaceMarks(text, Kind.LINK, others = { it.withTag(Kind.BOLD, "b").withTag(Kind.ITALIC, "i") }) { link ->
        """<a href="${link.address.escaped()}">${link.text}</a>"""
    }

private fun String.withTag(
    kind: Kind,
    tag: String,
): String = replaceMarks(this, kind) { "<$tag>${it.text}</$tag>" }

// Only the spaces at the start of a line have a meaning, and the others let the text wrap.
private fun codeText(code: String): String {
    val text = code.trimStart()
    return "&nbsp;".repeat(code.length - text.length) + text.escaped()
}

private fun String.escaped(): String =
    ENTITIES.entries.fold(replace(AMPERSAND, "&amp;")) { text, (character, entity) ->
        text.replace(oldValue = character, newValue = entity)
    }

private val ENTITIES = mapOf("<" to "&lt;", ">" to "&gt;", "\"" to "&quot;")

// The value of a variable has a number for each sign that could be Markdown, and it must show as the sign.
private val AMPERSAND = Regex("&(?!#[0-9]+;)")
