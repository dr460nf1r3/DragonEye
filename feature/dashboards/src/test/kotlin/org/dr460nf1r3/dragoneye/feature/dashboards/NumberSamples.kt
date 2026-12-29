package org.dr460nf1r3.dragoneye.feature.dashboards

import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.PanelRow
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult

private val PLAIN = STAT.copy(hasSparkline = false)
private val EMPTY = PanelResult(ready().copy(data = PanelData(frames = emptyList(), errors = emptyMap())))
private val SEVERAL = seriesResult("web-1" to 40.0, "web-2" to 85.0, "db-1" to 99.0)

private fun number(
    title: String,
    content: PanelContent.Stat = PLAIN,
    options: FieldOptions = PERCENT,
): Panel =
    panel(key = title, grid = GridPosition(x = 0, y = 0, width = 6, height = 4), content = content, options = options)

private fun seriesResult(vararg series: Pair<String, Double>): PanelResult {
    val frames = series.flatMap { (name, middle) -> data(name, middle).frames }
    return PanelResult(ready().copy(data = PanelData(frames, errors = emptyMap())))
}

/** One number in each card, in each state that it can have. */
internal val NUMBERS: DashboardState.Content =
    contentOf(
        number("Rules total", options = FieldOptions()) to PanelResult(ready(middle = 86.0)),
        number("Memory") to PanelResult(ready(middle = 40.0)),
        number("Firing now") to PanelResult(ready(middle = 92.0)),
        number("Critical") to PanelResult(ready(middle = 110.0)),
        number("CPU", STAT) to PanelResult(ready(middle = 50.0)),
        number("Load", STAT) to PanelResult(ready(middle = 92.0)),
        number("Hosts") to SEVERAL,
        number("Last build", PLAIN.copy(textMode = PanelContent.TextMode.NAME)) to
            PanelResult(ready("v2.53.1-rc.0+build.20260310")),
        number("Requests") to PanelResult(error = StackError.QueryFailed("parse error at char 5")),
        number("Uptime") to PanelResult(ready(middle = 92.0), error = StackError.Server(500, "timeout")),
        number("Pending") to EMPTY,
    )

private val BARS =
    PERCENT.copy(cell = CellStyle(look = CellStyle.Look.Gauge(BarGauge.DisplayMode.BASIC, BarGauge.ValueMode.TEXT)))

/** Panels whose content was cut on a phone. */
internal val BARS_AND_TABLE: DashboardState.Content =
    contentOf(
        panel(key = "Two disks", content = BAR_GAUGE, options = PERCENT) to seriesResult("/" to 40.0, "/home" to 85.0),
        panel(key = "Load of the hosts", content = BAR_GAUGE, options = PERCENT) to
            seriesResult("web-1" to 40.0, "web-2" to 85.0, "db-1" to 99.0, "db-2" to 20.0),
        tablePanel("Disks", "Used" to BARS) to
            tableResult(
                "Host" to Column.Texts(List(3) { "node-$it.monitoring.europe-west.example.org" }),
                "Files" to Column.Numbers(listOf(1200.0, 87.0, 40_321.0)),
                "Used" to Column.Numbers(listOf(41.0, 74.0, 96.0)),
            ),
        tablePanel("Disks with their inodes", "Used" to BARS, "Inodes" to BARS, "Growth" to BARS) to
            tableResult(
                "Host" to Column.Texts(List(3) { "node-$it" }),
                "Used" to Column.Numbers(listOf(41.0, 74.0, 96.0)),
                "Inodes" to Column.Numbers(listOf(12.0, 8.0, 30.0)),
                "Growth" to Column.Numbers(listOf(1.0, 2.0, 3.0)),
            ),
    )

private fun contentOf(vararg panels: Pair<Panel, PanelResult>): DashboardState.Content =
    WORKING.copy(
        variables = emptyList(),
        links = emptyList(),
        rows = listOf(PanelRow(key = "0", title = null, isCollapsed = false, panels = panels.map { it.first })),
        results = panels.associate { (panel, result) -> panel.key to result },
    )
