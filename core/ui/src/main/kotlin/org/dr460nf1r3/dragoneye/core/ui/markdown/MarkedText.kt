package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress

// Different marks can be inside of each other. A line of underscores has a mark inside of a mark for each of them.
private const val DEEPEST_MARK = 8

private val CODE_STYLE = SpanStyle(fontFamily = FontFamily.Monospace)
private val BOLD_STYLE = SpanStyle(fontWeight = FontWeight.Bold)
private val ITALIC_STYLE = SpanStyle(fontStyle = FontStyle.Italic)

/** A line or a paragraph with its marks as styles. A link does nothing until [withLinks]. */
internal fun markedText(source: String): AnnotatedString = buildAnnotatedString { appendMarked(source, depth = 0) }

private fun AnnotatedString.Builder.appendMarked(
    source: String,
    depth: Int,
) {
    var end = 0
    if (depth < DEEPEST_MARK) {
        marksIn(source).forEach { mark ->
            append(source.substring(startIndex = end, endIndex = mark.start))
            appendMark(mark, source, depth)
            end = mark.end
        }
    }
    append(source.substring(end))
}

private fun AnnotatedString.Builder.appendMark(
    mark: MarkdownMark,
    source: String,
    depth: Int,
) {
    when (mark.kind) {
        MarkdownMark.Kind.CODE -> {
            withStyle(CODE_STYLE) { append(mark.text) }
        }

        MarkdownMark.Kind.LINK -> {
            val isImage = source.getOrNull(mark.start - 1) == '!'
            val link = LinkAnnotation.Clickable(tag = mark.address, linkInteractionListener = null)
            if (isImage) {
                append(source.substring(startIndex = mark.start, endIndex = mark.end))
            } else {
                withLink(link) { append(mark.text) }
            }
        }

        MarkdownMark.Kind.BOLD -> {
            withStyle(BOLD_STYLE) { appendMarked(mark.text, depth + 1) }
        }

        MarkdownMark.Kind.ITALIC -> {
            withStyle(ITALIC_STYLE) { appendMarked(mark.text, depth + 1) }
        }
    }
}

/** Each link asks the [opener], which shows the whole address and opens it only after a confirmation. */
internal fun AnnotatedString.withLinks(
    look: SpanStyle,
    opener: AddressOpener,
): AnnotatedString =
    if (!hasLinkAnnotations(start = 0, end = length)) {
        this
    } else {
        mapAnnotations { range ->
            val link = range.item as? LinkAnnotation.Clickable
            if (link == null) {
                range
            } else {
                AnnotatedString.Range(item = link.opening(look, opener), start = range.start, end = range.end)
            }
        }
    }

private fun LinkAnnotation.Clickable.opening(
    look: SpanStyle,
    opener: AddressOpener,
) = LinkAnnotation.Clickable(tag, TextLinkStyles(look)) { opener.open(ServerAddress(tag)) }
