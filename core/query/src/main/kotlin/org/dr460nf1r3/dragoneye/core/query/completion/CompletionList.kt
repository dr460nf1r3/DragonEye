package org.dr460nf1r3.dragoneye.core.query.completion

import org.dr460nf1r3.dragoneye.core.model.StackError

/** The entries for a place in a query. An entry replaces the text from [start] to [end], without the end itself. */
public data class CompletionList(
    val start: Int,
    val end: Int,
    val entries: List<Completion>,
    /** The reason why the names of the stack are not in the list. The functions are there without the stack. */
    val error: StackError? = null,
) {
    public data class Edit(
        val query: String,
        val cursor: Int,
    )
}

/** The query and the place of the cursor after the user takes the [entry]. */
public fun CompletionList.insert(
    entry: Completion,
    query: String,
): CompletionList.Edit {
    val changed = query.replaceRange(startIndex = start, endIndex = end, replacement = entry.insertion)
    return CompletionList.Edit(changed, start + entry.cursor)
}
