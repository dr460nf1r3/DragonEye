package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel

@Immutable
internal data class PanelRow(
    val key: String,
    val title: String?,
    val isCollapsed: Boolean,
    val panels: List<Panel>,
)
