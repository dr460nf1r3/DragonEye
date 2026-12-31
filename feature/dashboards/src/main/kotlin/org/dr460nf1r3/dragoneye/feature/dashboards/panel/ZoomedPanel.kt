package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.links.addressOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.shownValues
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.ZoneId

internal fun LoadedDashboard.Ready.find(key: PanelKey): Panel? =
    resolved.rows.firstNotNullOfOrNull { row -> row.panels.find { it.key == key } }

/** The [device] is the zone of the phone. */
internal fun LoadedDashboard.Ready.stateOf(
    key: PanelKey,
    result: PanelResult,
    zoom: TimeRange?,
    device: ZoneId,
): FullScreenPanelState =
    find(key)?.let { panel -> toContent(panel = panel, result = result, zoom = zoom, device = device) }
        ?: if (isLoading) FullScreenPanelState.Loading else FullScreenPanelState.Failed(StackError.NotFound)

private fun LoadedDashboard.Ready.toContent(
    panel: Panel,
    result: PanelResult,
    zoom: TimeRange?,
    device: ZoneId,
): FullScreenPanelState.Content {
    val problem = problem ?: result.error
    return FullScreenPanelState.Content(
        panel = panel,
        result = result,
        viewport = zoom ?: result.answer?.range,
        isZoomed = zoom != null,
        isRangeApplicable = zoom != null && snapshot == null && panel.query.timeShift == null,
        zone = resolved.dashboard.zoneOf(panel).toZoneId(device),
        snapshot = snapshot,
        problem = problem,
        time = result.answer?.let { DataTime(it.readAt, isOutdated = problem != null) },
        address =
            resolved
                .addressOf(panel = panel.key, grafanaUrl = profile.grafanaUrl, window = window)
                .takeIf { panel.content is PanelContent.Unsupported },
        dashboard =
            ShownDashboard(
                uid = resolved.dashboard.uid,
                title = resolved.dashboard.title,
                window = zoom?.toWindow() ?: window,
                values = resolved.variables.shownValues(),
            ),
    )
}

/** With the queries of the panel, its links and the ones of its values in the [zoomed] dashboard. */
internal suspend fun FullScreenPanelState.withQueries(
    feed: PanelFeed,
    zoomed: LoadedDashboard.Ready,
): FullScreenPanelState =
    if (this is FullScreenPanelState.Content) {
        val links = feed.links(zoomed, panel.key)
        copy(
            panel = links?.run { panel.copy(fields = fields) } ?: panel,
            queries = feed.expressions(zoomed, panel.key),
            logs = feed.logs(zoomed, panel.key),
            links = links?.own.orEmpty(),
        )
    } else {
        this
    }

/** With the period of the chart in place of the one of the dashboard. Null keeps the dashboard as it is. */
internal fun LoadedDashboard.Ready.zoomedTo(
    zoom: TimeRange?,
    key: PanelKey,
): LoadedDashboard.Ready =
    if (zoom == null) {
        this
    } else {
        copy(
            window = zoom.toWindow(),
            resolved = resolved.copy(rows = resolved.rows.map { it.withOwnTime(key) }),
        )
    }

// The chart already shows the shifted time, so the query must not shift it again.
private fun Row.withOwnTime(key: PanelKey): Row =
    copy(
        panels =
            panels.map { panel ->
                val query = panel.query.copy(relativeTime = null, timeShift = null)
                if (panel.key == key) panel.copy(query = query) else panel
            },
    )
