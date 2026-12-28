package org.dr460nf1r3.dragoneye.feature.query.console

import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList

internal data class Suggestions(
    val list: CompletionList,
    /** The user asked for the list, so it also opens to say that there is nothing. */
    val isManual: Boolean,
) {
    val isVisible: Boolean get() = isManual || list.entries.isNotEmpty() || list.error != null
}

/**
 * The list for the text [after] a change, until the stack gives a new one. Null if the change is not in the word that
 * the entries replace, or if no entry fits any longer.
 */
internal fun Suggestions.narrowed(
    before: String,
    after: String,
    cursor: Int,
): Suggestions? {
    val end = list.end + after.length - before.length
    val isInWord =
        cursor in list.start..end &&
            after.startsWith(before.take(list.start)) &&
            after.endsWith(before.drop(list.end))
    if (!isInWord) return null
    val typed = after.take(cursor).drop(list.start)
    val entries = list.entries.filter { it.label.contains(typed, ignoreCase = true) }
    return if (entries.isEmpty()) null else copy(list = list.copy(end = end, entries = entries))
}
