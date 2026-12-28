package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.StateFlow
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.queryview.SavedDraft

/** The query in the editor with its cursor, and the last one that ran. */
internal class QueryDraft(
    saved: SavedStateHandle,
    first: ConsoleQuery?,
) {
    private val draft = SavedDraft(saved, ConsoleQuery.serializer(), first = first ?: ConsoleQuery())
    val query: StateFlow<ConsoleQuery> = draft.query
    val expression: String get() = query.value.expression

    /** The number of characters before the cursor. */
    var cursor: Int = expression.length

    var lastRun: ConsoleQuery? by draft::lastRun

    fun write(query: ConsoleQuery) {
        draft.write(query)
    }

    fun write(
        text: String,
        cursor: Int,
    ) {
        this.cursor = cursor
        write(query.value.copy(expression = text))
    }
}
