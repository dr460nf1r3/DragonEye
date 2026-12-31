package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import java.time.Instant

@Immutable
internal data class RecentItem(
    val dashboard: DashboardSummary,
    val openedAt: Instant,
)
