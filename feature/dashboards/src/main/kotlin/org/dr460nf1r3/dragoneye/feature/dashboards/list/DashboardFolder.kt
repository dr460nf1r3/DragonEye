package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary

/** A null [name] is for the dashboards that are in no folder. */
@Immutable
internal data class DashboardFolder(
    val name: String?,
    val dashboards: List<DashboardSummary>,
)
