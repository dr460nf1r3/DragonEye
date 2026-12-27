package org.dr460nf1r3.dragoneye.feature.query.target.listing

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** The chosen values of one part of a filter, as names, which Android can save. It starts with the [first] ones. */
internal class SavedChoice(
    saved: SavedStateHandle,
    key: String,
    first: List<String> = emptyList(),
) {
    private val names = saved.getMutableStateFlow(key, ArrayList(first))

    val values: Flow<Set<String>> = names.map { it.toSet() }

    fun toggle(name: String) {
        names.update { ArrayList(if (name in it) it - name else it + name) }
    }

    fun clear() {
        names.value = ArrayList()
    }
}
