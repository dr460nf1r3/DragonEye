package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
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
        val snapshot: SnapshotAge?,
        /** What the query console can run. */
        val queries: List<PanelExpression> = emptyList(),
        /** The links of the panel itself. */
        val links: List<ResolvedLink> = emptyList(),
        /** The address of the panel in the web interface. Null if the app draws the panel itself. */
        val address: String? = null,
    ) : FullScreenPanelState
}
