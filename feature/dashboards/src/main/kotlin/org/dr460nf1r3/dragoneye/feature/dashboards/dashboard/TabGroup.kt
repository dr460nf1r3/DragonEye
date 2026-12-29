package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.runtime.Immutable

/** Tabs next to each other. The [parent] is the key of the row or the tab around them. */
@Immutable
internal data class TabGroup(
    val parent: String,
    val tabs: List<Tab>,
    val isInner: Boolean,
) {
    data class Tab(
        val key: String,
        val title: String,
    )
}
