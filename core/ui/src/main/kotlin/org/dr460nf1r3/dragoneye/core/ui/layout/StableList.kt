package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.runtime.Immutable

/** A list that never changes. Compose does not draw an element again while its list is equal. */
@Immutable
public data class StableList<out T>(
    private val items: List<T>,
) : List<T> by items
