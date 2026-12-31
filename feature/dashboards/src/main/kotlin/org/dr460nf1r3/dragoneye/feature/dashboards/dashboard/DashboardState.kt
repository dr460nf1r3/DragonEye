package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.variableview.VariableSource
import org.dr460nf1r3.dragoneye.feature.dashboards.event.EventSettings
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.RefusedStar
import java.time.ZoneId
import kotlin.time.Duration

@Immutable
internal sealed interface DashboardState {
    data object Loading : DashboardState

    data class Failed(
        val error: StackError,
    ) : DashboardState

    data class Content(
        val title: String,
        val isStarred: Boolean,
        val window: TimeWindow,
        /** The time that [window] is at the moment, as a start for the choice of another one. */
        val period: TimeRange,
        val refresh: Duration?,
        val zone: ZoneId,
        /** Only the panels that do not have the zone of the dashboard. */
        val panelZones: Map<PanelKey, ZoneId> = emptyMap(),
        val variables: List<ResolvedVariable>,
        /** True if a variable has a value of the user or of a link. */
        val hasOwnValues: Boolean = false,
        val links: List<ResolvedLink>,
        val rows: List<PanelRow>,
        /** The panels that a condition hides, because they have data or because they have none. */
        val hiddenPanels: Set<PanelKey> = emptySet(),
        /** The parts of the dashboard that the app could not read. */
        val notices: Set<DashboardNotice> = emptySet(),
        /** A panel without a result was not visible yet, or is not in the snapshot. */
        val results: Map<PanelKey, PanelResult>,
        /** The annotations and the alert states. A chart that cannot have any has no entry. */
        val events: Map<PanelKey, List<ChartEvent>> = emptyMap(),
        /** Null if the dashboard has nothing to switch, because it is a snapshot. */
        val eventSettings: EventSettings? = null,
        /** Null while the dashboard is live. */
        val snapshot: DashboardSnapshot?,
        /** Null until a panel has an answer. */
        val time: DataTime?,
        val problem: StackError?,
        val refusedStar: RefusedStar? = null,
        val isRefreshing: Boolean,
    ) : DashboardState
}

// One time in the bar is right for all panels that are about as old as the newest one.
private val SAME_TIME = java.time.Duration.ofMinutes(5)

internal fun DashboardState.Content.isOlder(panel: PanelKey): Boolean {
    val readAt = results[panel]?.answer?.readAt
    return readAt != null && time != null && readAt < time.readAt - SAME_TIME
}

/** What a sheet of the variables shows. */
internal fun DashboardState.Content.variableSource() =
    VariableSource(
        dashboard = variables,
        sections = rows.associate { SectionKey(it.key) to it.variables },
        isChanged = hasOwnValues,
    )

internal fun DashboardState.Content.zoneOf(panel: PanelKey): ZoneId = panelZones[panel] ?: zone

internal fun DashboardState.shown(uid: String): ShownDashboard? =
    (this as? DashboardState.Content)?.run {
        ShownDashboard(uid = uid, title = title, window = window, values = variables.shownValues())
    }
