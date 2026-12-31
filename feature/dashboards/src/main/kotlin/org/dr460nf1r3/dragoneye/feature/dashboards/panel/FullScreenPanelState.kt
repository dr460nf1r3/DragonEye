package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownPanel
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.ZoneId

@Immutable
internal sealed interface FullScreenPanelState {
    data object Loading : FullScreenPanelState

    data class Failed(
        val error: StackError,
    ) : FullScreenPanelState

    data class Content(
        val panel: Panel,
        val result: PanelResult,
        /** The time that the chart shows. Null until the panel has an answer. */
        val viewport: TimeRange?,
        val isZoomed: Boolean,
        /** False if the dashboard cannot show the time of this panel, for example in a snapshot. */
        val isRangeApplicable: Boolean,
        val zone: ZoneId,
        val problem: StackError?,
        /** Null while the dashboard is live. */
        val snapshot: DashboardSnapshot?,
        /** Null until the panel has an answer. */
        val time: DataTime? = null,
        /** What the query console can run. */
        val queries: List<PanelExpression> = emptyList(),
        /** The links of the panel itself. */
        val links: List<ResolvedLink> = emptyList(),
        /** The address of the panel in the web interface. Null if the app draws the panel itself. */
        val address: String? = null,
        /** What the log screen can show. */
        val logs: List<PanelLogs> = emptyList(),
        /** The annotations and the alert states of the panel. Null if it cannot have any. */
        val events: List<ChartEvent>? = null,
        /** True if a hold on the chart can add an annotation. */
        val isAddingAllowed: Boolean = false,
        /** Where the panel is, for a reader outside of this screen. */
        val dashboard: ShownDashboard? = null,
    ) : FullScreenPanelState
}

internal val FullScreenPanelState.problemOfStack: StackError?
    get() =
        when (this) {
            FullScreenPanelState.Loading -> null
            is FullScreenPanelState.Failed -> error
            is FullScreenPanelState.Content -> problem
        }

internal fun FullScreenPanelState.shown(): ShownPanel? {
    val content = this as? FullScreenPanelState.Content
    return content?.dashboard?.let {
        ShownPanel(dashboard = it, key = content.panel.key, title = content.panel.title)
    }
}
