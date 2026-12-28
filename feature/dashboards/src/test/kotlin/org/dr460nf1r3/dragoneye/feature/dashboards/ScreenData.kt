package org.dr460nf1r3.dragoneye.feature.dashboards

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Dashboards
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.PanelRow
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

internal val CPU_CHART =
    panel(
        key = "cpu",
        title = "CPU usage",
        grid = GridPosition(x = 0, y = 4, width = 12, height = 8),
        options = PERCENT,
    )

private val TOP_PANELS: List<Panel> =
    listOf(
        panel(
            key = "load",
            title = "Load",
            grid = GridPosition(x = 0, y = 0, width = 6, height = 4),
            content = STAT,
            options = PERCENT,
        ),
        panel(
            key = "disk",
            title = "Disk full",
            grid = GridPosition(x = 6, y = 0, width = 6, height = 4),
            content = GAUGE,
            options = PERCENT,
        ),
        panel(
            key = "uptime",
            title = "Uptime",
            grid = GridPosition(x = 12, y = 0, width = 6, height = 4),
            content = STAT,
        ),
        panel(
            key = "map",
            title = "Data centers",
            grid = GridPosition(x = 18, y = 0, width = 6, height = 4),
            content = PanelContent.Unsupported("geomap"),
        ),
        CPU_CHART,
        panel(key = "network", title = "Network", grid = GridPosition(x = 12, y = 4, width = 12, height = 8)),
    )

private val RESULTS: Map<PanelKey, PanelResult> =
    mapOf(
        PanelKey("load") to PanelResult(ready("load", middle = 92.0)),
        PanelKey("disk") to PanelResult(ready("disk", middle = 40.0)),
        PanelKey("uptime") to PanelResult(ready("node-1"), error = StackError.Server(500, "timeout")),
        PanelKey("cpu") to PanelResult(ready("node-1")),
        PanelKey("network") to PanelResult(error = StackError.QueryFailed("parse error at char 5")),
    )

internal val CONTENT =
    DashboardState.Content(
        title = "Node overview",
        isStarred = true,
        window = LAST_3_HOURS,
        period = RANGE,
        refresh = 30.seconds,
        zone = UTC,
        variables =
            listOf(
                customVariable(
                    name = "job",
                    options = listOf("node", "mysql"),
                    chosen = listOf("node", "mysql"),
                    isMulti = true,
                ),
                customVariable("instance", listOf("server-1:9100"), label = "Instance"),
            ),
        links =
            listOf(
                ResolvedLink("Disks", OneDashboard("disks", DashboardStart())),
                ResolvedLink("Linux", Dashboards(listOf("os"), DashboardStart())),
                ResolvedLink("Runbook", Browser("https://docs.example/runbook")),
            ),
        rows =
            listOf(
                PanelRow(key = "0", title = null, isCollapsed = false, panels = TOP_PANELS),
                PanelRow(key = "1", title = "Memory", isCollapsed = true, panels = TOP_PANELS.take(2)),
            ),
        results = RESULTS,
        snapshot = null,
        time = DataTime(NOW - Duration.ofMinutes(2)),
        problem = null,
        isRefreshing = false,
    )

/** All panels have data, for the images of the user documentation. */
internal val WORKING: DashboardState.Content =
    CONTENT.copy(
        variables =
            listOf(
                customVariable("job", listOf("node")),
                customVariable("instance", listOf("web-1:9100"), label = "Instance"),
            ),
        rows =
            CONTENT.rows.map { row ->
                val half = GridPosition(x = 0, y = 0, width = 12, height = 4)
                val (load, disk) = TOP_PANELS
                val network =
                    panel(
                        key = "network",
                        title = "Network traffic",
                        grid = GridPosition(x = 12, y = 4, width = 12, height = 8),
                        options = FieldOptions(unit = "bps"),
                    )
                row.copy(
                    panels = listOf(load.copy(grid = half), disk.copy(grid = half.copy(x = 12)), CPU_CHART, network),
                )
            },
        results =
            mapOf(
                PanelKey("load") to PanelResult(ready("web-1", middle = 40.0)),
                PanelKey("disk") to PanelResult(ready("web-1", middle = 60.0)),
                PanelKey("cpu") to PanelResult(ready("web-1", middle = 30.0)),
                PanelKey("network") to PanelResult(ready("web-1", middle = 48_000_000.0)),
            ),
    )

private val SAVED_AT = NOW - Duration.ofMinutes(20)

/** The last panels in the saved data are missing, and one is an hour older than the others. */
internal val OFFLINE: DashboardState.Content =
    WORKING.copy(
        results =
            mapOf(
                PanelKey("load") to PanelResult(ready("web-1", middle = 40.0)),
                PanelKey("cpu") to PanelResult(ready("web-1", 30.0).copy(readAt = SAVED_AT - Duration.ofHours(1))),
            ),
        snapshot =
            snapshot(dashboard(), panels = mapOf(PanelKey("load") to data(), PanelKey("cpu") to data()))
                .copy(omitted = mapOf(PanelKey("network") to Omission.TOO_LARGE)),
        time = DataTime(SAVED_AT, isOutdated = true),
        problem = StackError.Unreachable,
    )
