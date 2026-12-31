package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits

/** Writes a list with one line for each entry. */
internal class Listing<T>(
    private val unit: ResultSize.Unit,
    private val limit: Int = AssistantLimits.ROWS,
    private val line: (T) -> String,
) {
    /** The [notes] come before the list. With [hasMore], the server has more entries than the [entries]. */
    fun answer(
        entries: List<T>,
        notes: List<String> = emptyList(),
        hasMore: Boolean = false,
    ): ToolAnswer.Read {
        val shown = entries.take(limit)
        val left = entries.size - shown.size
        val end =
            when {
                left > 0 -> "[$left more are missing. Ask for less.]"
                hasMore -> "[The server has more. Ask for less, or for another period.]"
                entries.isEmpty() -> "[Nothing found.]"
                else -> null
            }
        val text = (notes + shown.map(line) + listOfNotNull(end)).joinToString("\n")
        return ToolAnswer.Read(text, ResultSize(shown.size, unit, isPartial = left > 0 || hasMore))
    }
}
