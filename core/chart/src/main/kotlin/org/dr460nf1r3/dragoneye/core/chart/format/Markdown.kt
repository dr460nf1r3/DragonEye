package org.dr460nf1r3.dragoneye.core.chart.format

private val CODE = Regex("""`([^`]+)`""")
private val LINK = Regex("""\[([^\]]+)\]\(([^) \t]+)\)""")
private const val MARKED = """([^ \t](?:.*?[^ \t])?)"""

// An underscore inside a name is not a mark.
private const val NO_NAME_BEFORE = """(?<![\p{L}\p{N}_])"""
private const val NO_NAME_AFTER = """(?![\p{L}\p{N}_])"""
private val BOLD = Regex("""\*\*$MARKED\*\*|${NO_NAME_BEFORE}__${MARKED}__$NO_NAME_AFTER""")
private val ITALIC = Regex("""\*$MARKED\*|${NO_NAME_BEFORE}_${MARKED}_$NO_NAME_AFTER""")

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
            lines.joinToString("<br>", prefix = "<p>", postfix = "</p>") { inline(it.trim()) }
        }

        is MarkdownBlock.Bullets -> {
            items.joinToString("", prefix = "<ul>", postfix = "</ul>") {
                "<li>${inline(it)}</li>"
            }
        }

        is MarkdownBlock.Code -> {
            lines.joinToString("<br>", prefix = "<p><tt>", postfix = "</tt></p>") { codeText(it) }
        }
    }

// The code itself and the address of a link have no emphasis.
private fun inline(text: String): String {
    val code = CODE.findAll(text).map { "<tt>${codeText(it.groupValues.last())}</tt>" }.toList()
    return text
        .split(CODE)
        .mapIndexed { index, part -> emphasized(part) + code.getOrElse(index) { "" } }
        .joinToString("")
}

private fun emphasized(text: String): String {
    val pieces = text.split(LINK).map { part -> part.replaceWith(BOLD, "b").replaceWith(ITALIC, "i") }
    val links =
        LINK.findAll(text).map { match ->
            val (label, address) = match.destructured
            """<a href="${address.escaped()}">$label</a>"""
        }
    return pieces.zip(links.toList() + "") { piece, link -> piece + link }.joinToString("")
}

private fun String.replaceWith(
    pattern: Regex,
    tag: String,
): String = replace(pattern) { match -> "<$tag>${match.groupValues.drop(1).joinToString("")}</$tag>" }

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
