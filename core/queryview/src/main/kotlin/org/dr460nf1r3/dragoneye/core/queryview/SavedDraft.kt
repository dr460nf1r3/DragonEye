package org.dr460nf1r3.dragoneye.core.queryview

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

private const val QUERY = "query"
private const val LAST_RUN = "last_run"

/** The query in the editor and the last one that ran. Both are still there after the end of the process. */
public class SavedDraft<T : Any>(
    private val saved: SavedStateHandle,
    private val format: KSerializer<T>,
    first: T,
) {
    private val current = MutableStateFlow(read(QUERY) ?: first)
    public val query: StateFlow<T> = current.asStateFlow()

    /** False until the first [write]. */
    public val isKept: Boolean get() = QUERY in saved

    public var lastRun: T?
        get() = read(LAST_RUN)
        set(value) {
            if (value == null) saved.remove<String>(LAST_RUN) else keep(LAST_RUN, value)
        }

    public fun write(query: T) {
        current.value = query
        keep(QUERY, query)
    }

    private fun read(key: String): T? = saved.get<String>(key)?.let { Json.decodeFromString(format, it) }

    private fun keep(
        key: String,
        query: T,
    ) {
        saved[key] = Json.encodeToString(format, query)
    }
}
