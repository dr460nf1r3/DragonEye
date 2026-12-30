package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.StateFlow
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.queryview.SavedDraft
import org.dr460nf1r3.dragoneye.core.queryview.SavedValue

/** The query in the editor with its cursor, the one of the other language, and the last one that ran. */
internal class QueryDraft(
    saved: SavedStateHandle,
    first: ConsoleQuery?,
) {
    private val draft = SavedDraft(saved, ConsoleQuery.serializer(), first = first ?: ConsoleQuery())
    private var parked: ConsoleQuery? by SavedValue(saved, key = "parked", format = ConsoleQuery.serializer())::value
    val query: StateFlow<ConsoleQuery> = draft.query
    val expression: String get() = query.value.expression

    /** The number of characters before the cursor. */
    var cursor: Int = expression.length

    var lastRun: ConsoleQuery? by draft::lastRun

    /** Each language keeps its own text. The mode and the period are the same for both. */
    fun switchTo(language: QueryLanguage) {
        val before = query.value
        val other = parked?.takeIf { it.language == language } ?: ConsoleQuery(language = language)
        parked = before
        write(other.copy(mode = before.mode, window = before.window))
        cursor = expression.length
    }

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
