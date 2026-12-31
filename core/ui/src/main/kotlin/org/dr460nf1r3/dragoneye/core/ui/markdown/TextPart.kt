package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.AnnotatedString

/** A [MarkdownBlock] whose text already has its marks. */
@Immutable
internal sealed interface TextPart {
    data class Heading(
        val text: AnnotatedString,
    ) : TextPart

    data class Paragraph(
        val text: AnnotatedString,
    ) : TextPart

    data class Listing(
        val items: List<Item>,
    ) : TextPart

    data class Code(
        val code: CodeText,
        /** False while the rest of the code is still on its way. */
        val isComplete: Boolean,
    ) : TextPart

    /** Each row has a cell for each column. */
    data class Table(
        val header: List<AnnotatedString>,
        val rows: List<List<AnnotatedString>>,
    ) : TextPart

    /** Says that [count] of [what] are in the text and not here. */
    data class Missing(
        val what: What,
        val count: Int,
    ) : TextPart {
        enum class What { LINES, ITEMS, ROWS, COLUMNS }
    }

    @Immutable
    data class Item(
        val text: AnnotatedString,
        val depth: Int,
        val number: String?,
    )
}
