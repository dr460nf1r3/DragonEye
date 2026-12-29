package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Text.Format
import java.time.ZoneId

// The signs of HTML, and in Markdown also the ones of headings, lists, code, emphasis, links, images and tables.
private const val HTML_MARKS = "&<>\"'"
private const val MARKDOWN_MARKS = "$HTML_MARKS\\`*_[]()#+-!|~\n\r"

/** Writes the content of a text panel. A free value cannot add markup, whatever format its reference has. */
internal class ContentWriter(
    private val content: Format,
    zone: ZoneId,
) : TextWriter({ value -> value.fixedText ?: markupFree(value.values.joinToString(", "), content) }, zone) {
    override fun textOf(
        value: ReferencedValue,
        reference: Reference,
    ): String =
        reference.format?.takeIf { value.isFree }?.let { markupFree(formatted(value, it, zone), content) }
            ?: super.textOf(value, reference)
}

private fun markupFree(
    text: String,
    content: Format,
): String {
    val marks =
        when (content) {
            Format.CODE -> ""
            Format.HTML -> HTML_MARKS
            Format.MARKDOWN -> MARKDOWN_MARKS
        }
    return text.map { if (it in marks) "&#${it.code};" else "$it" }.joinToString("")
}
