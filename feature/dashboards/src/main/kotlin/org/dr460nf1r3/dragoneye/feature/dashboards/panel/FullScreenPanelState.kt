package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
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
        /** What the log screen can show. */
        val logs: List<PanelLogs> = emptyList(),
    ) : FullScreenPanelState
}

internal val FullScreenPanelState.problemOfStack: StackError?
    get() =
        when (this) {
            FullScreenPanelState.Loading -> null
            is FullScreenPanelState.Failed -> error
            is FullScreenPanelState.Content -> problem
        }
