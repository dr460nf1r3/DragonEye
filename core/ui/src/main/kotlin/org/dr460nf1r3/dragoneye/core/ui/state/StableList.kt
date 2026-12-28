package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.Immutable

/** A list that never changes. Compose does not draw a composable again while its list is equal. */
@Immutable
public data class StableList<out T>(
    private val items: List<T>,
) : List<T> by items
