package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What a link to tagged dashboards leads to. */
@Immutable
internal sealed interface LinkedDashboards {
    val title: String

    data class Loading(
        override val title: String,
    ) : LinkedDashboards

    data class Failed(
        override val title: String,
        val error: StackError,
    ) : LinkedDashboards

    data class Found(
        override val title: String,
        val dashboards: List<DashboardSummary>,
        val start: DashboardStart,
    ) : LinkedDashboards
}
