package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable

/** A part of the dashboard with its own panels: a row, or the selected one of some tabs. */
@Immutable
internal data class PanelRow(
    val key: String,
    /** Null if there is no header. */
    val title: String?,
    val isCollapsed: Boolean,
    val panels: List<Panel>,
    /** They count only here and in the rows inside. */
    val variables: List<ResolvedVariable> = emptyList(),
    /** Null for a row. */
    val tabs: TabGroup? = null,
)
