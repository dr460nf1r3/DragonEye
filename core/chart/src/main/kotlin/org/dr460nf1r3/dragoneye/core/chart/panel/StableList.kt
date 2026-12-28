package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Immutable

/** A list that never changes. Compose does not draw a panel again while its list is equal. */
@Immutable
internal data class StableList<out T>(
    private val items: List<T>,
) : List<T> by items
