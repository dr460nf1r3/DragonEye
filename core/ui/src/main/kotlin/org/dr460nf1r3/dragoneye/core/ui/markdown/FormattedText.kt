package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.limited
import org.dr460nf1r3.dragoneye.core.model.visibleText

// The layout of a text without a limit stops the app. These are far above an answer that somebody reads on a phone.
private const val LONGEST_TEXT = 60_000
private const val MOST_LINES = 2_000

/** A text in Markdown that [FormattedContent] can draw. */
@Immutable
@ConsistentCopyVisibility
public data class FormattedText internal constructor(
    internal val parts: List<TextPart>,
) {
    val isEmpty: Boolean get() = parts.isEmpty()
}

/**
 * Reads a text in Markdown that comes from outside, for example from a model. An image and HTML stay as their source
 * text, so nothing loads. A sign that nobody sees is shown as its number. With [isOpen], more of the text will arrive,
 * so a mark without its end does not show for a moment. It can take long, so do not call it on the main thread.
 */
public fun formattedText(
    markdown: String,
    isOpen: Boolean = false,
): FormattedText {
    val text = visibleText(limited(markdown.replace(oldValue = "\r\n", newValue = "\n"), LONGEST_TEXT))
    val lines = (if (isOpen) withoutOpenMarks(text) else text).lineSequence().take(MOST_LINES).toList()
    val missing = markdown.trimEnd().lineSequence().count() - MOST_LINES
    return FormattedText(textParts(markdownBlocks(lines)) + missingOf(TextPart.Missing.What.LINES, missing))
}
