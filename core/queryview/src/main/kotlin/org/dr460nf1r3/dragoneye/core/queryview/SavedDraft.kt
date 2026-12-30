package org.dr460nf1r3.dragoneye.core.queryview

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.KSerializer

/** The query in the editor and the last one that ran. Both are still there after the end of the process. */
public class SavedDraft<T : Any>(
    saved: SavedStateHandle,
    format: KSerializer<T>,
    first: T,
) {
    private val kept = SavedValue(saved, key = "query", format = format)
    private val current = MutableStateFlow(kept.value ?: first)
    public val query: StateFlow<T> = current.asStateFlow()

    /** False until the first [write]. */
    public val isKept: Boolean get() = kept.value != null

    public var lastRun: T? by SavedValue(saved, key = "last_run", format = format)::value

    public fun write(query: T) {
        current.value = query
        kept.value = query
    }
}
