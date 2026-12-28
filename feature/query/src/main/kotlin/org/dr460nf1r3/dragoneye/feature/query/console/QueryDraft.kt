package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

private const val QUERY = "query"
private const val LAST_RUN = "last_run"

/** The query in the editor and the last one that ran. Both are still there after the end of the process. */
internal class QueryDraft(
    private val saved: SavedStateHandle,
    first: ConsoleQuery?,
) {
    private val current = MutableStateFlow(read(QUERY) ?: first ?: ConsoleQuery())
    val query: StateFlow<ConsoleQuery> = current.asStateFlow()
    val expression: String get() = current.value.expression

    /** The number of characters before the cursor. */
    var cursor: Int = expression.length

    var lastRun: ConsoleQuery?
        get() = read(LAST_RUN)
        set(value) = keep(LAST_RUN, value)

    fun write(query: ConsoleQuery) {
        current.value = query
        keep(QUERY, query)
    }

    fun write(
        text: String,
        cursor: Int,
    ) {
        this.cursor = cursor
        write(current.value.copy(expression = text))
    }

    private fun read(key: String): ConsoleQuery? =
        saved.get<String>(key)?.let { Json.decodeFromString<ConsoleQuery?>(it) }

    private fun keep(
        key: String,
        query: ConsoleQuery?,
    ) {
        saved[key] = Json.encodeToString(query)
    }
}
