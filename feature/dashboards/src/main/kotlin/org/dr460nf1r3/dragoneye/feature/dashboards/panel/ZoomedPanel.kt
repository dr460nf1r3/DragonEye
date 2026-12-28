package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.dashboards.open.LoadedDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelFeed
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import java.time.Instant
import java.time.ZoneId

internal fun LoadedDashboard.Ready.find(key: PanelKey): Panel? =
    resolved.rows.firstNotNullOfOrNull { row -> row.panels.find { it.key == key } }

/** The [device] is the zone of the phone. The [now] is only necessary for the age of a snapshot. */
internal fun LoadedDashboard.Ready.toContent(
    panel: Panel,
    result: PanelResult,
    zoom: TimeRange?,
    now: Instant?,
    device: ZoneId,
): FullScreenPanelState.Content =
    FullScreenPanelState.Content(
        panel = panel,
        result = result,
        viewport = zoom ?: result.answer?.range,
        isZoomed = zoom != null,
        isRangeApplicable = zoom != null && snapshot == null && panel.query.timeShift == null,
        zone = resolved.dashboard.zoneOf(panel).toZoneId(device),
        snapshot = snapshot?.let { SnapshotAge(takenAt = it.takenAt, now = now ?: it.takenAt) },
        problem = problem ?: result.error,
    )

/** With the queries and the links of the panel in the [zoomed] dashboard. */
internal suspend fun FullScreenPanelState.withQueries(
    feed: PanelFeed,
    zoomed: LoadedDashboard.Ready,
): FullScreenPanelState =
    if (this is FullScreenPanelState.Content) {
        copy(queries = feed.expressions(zoomed, panel.key), links = feed.links(zoomed, panel.key))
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

/** Grafana reads digits as milliseconds since 1970. */
internal fun TimeRange.toWindow(): TimeWindow =
    TimeWindow(from = start.toEpochMilli().toString(), to = end.toEpochMilli().toString())

// The chart already shows the shifted time, so the query must not shift it again.
private fun Row.withOwnTime(key: PanelKey): Row =
    copy(
        panels =
            panels.map { panel ->
                val query = panel.query.copy(relativeTime = null, timeShift = null)
                if (panel.key == key) panel.copy(query = query) else panel
            },
    )
