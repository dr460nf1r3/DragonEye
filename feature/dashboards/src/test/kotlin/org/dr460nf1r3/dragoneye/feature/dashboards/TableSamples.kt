package org.dr460nf1r3.dragoneye.feature.dashboards

import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.PanelRow
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelState
import kotlin.math.sin

private val NODES = listOf("node-1.example.org", "node-2.example.org", "node-3.example.org")
private const val STEP = 180_000L
private val LIMITS =
    listOf(Thresholds.Step(null, "green"), Thresholds.Step(70.0, "orange"), Thresholds.Step(90.0, "red"))
private val LOAD = FieldOptions(unit = "percent", thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, LIMITS))

private val MANUAL = DataLink(title = "Manual of \${__value.text}", url = "https://docs.example.org/hosts")

/** The load of each host as a line, with a link to its manual. */
internal val LOAD_LINES: Panel =
    tablePanel(
        title = "Load of each host",
        "Host" to FieldOptions(links = listOf(MANUAL)),
        "Load" to LOAD.copy(decimals = 0),
    )

internal val LOAD_LINES_RESULT: PanelResult =
    tableResult(
        "Host" to Column.Texts(NODES),
        "Load" to
            Column.Nested(
                listOf(35.0, 74.0, 92.0).mapIndexed { index, middle ->
                    val values = List(60) { middle + 6 * sin(it / 5.0 + index) }
                    val times = Column.Times(List(values.size) { RANGE.start.toEpochMilli() + it * STEP })
                    listOf(frameOf("Time" to times, "Value" to Column.Numbers(values)).copy(value = values.last()))
                },
            ),
    )

/** The disks of each host in a table of its own. */
internal val DISKS: Panel =
    tablePanel(
        title = "Disks of each host",
        "Used" to LOAD.copy(cell = CellStyle(look = CellStyle.Look.ColoredBackground())),
    )

internal val DISKS_RESULT: PanelResult =
    tableResult(
        "Host" to Column.Texts(NODES),
        "Disks" to Column.Numbers(listOf(3.0, 3.0, 3.0)),
        ROW_TABLES to
            Column.Nested(
                listOf(listOf(41.0, 63.0, 96.0), listOf(22.0, 74.0, 12.0), listOf(38.0, 5.0, 81.0)).map { used ->
                    val mounts = Column.Texts(listOf("/", "/home", "/srv/media"))
                    listOf(frameOf("Mount point" to mounts, "Used" to Column.Numbers(used)))
                },
            ),
    )

private val CHOSEN = FieldOptions(cell = CellStyle(isFilterable = true))

/** A table whose dashboard has filters for two of its columns. */
internal val STORAGE: Panel =
    tablePanel(
        title = "Disks",
        "Server" to CHOSEN,
        "Mount" to CHOSEN,
        "Used" to LOAD,
        "Free" to FieldOptions(unit = "decgbytes"),
    )

internal val STORAGE_CONTENT: FullScreenPanelState.Content =
    FullScreenPanelState.Content(
        panel = STORAGE,
        result =
            tableResult(
                "Server" to Column.Texts(listOf("web-1", "web-2", "db-1", "db-2", "backup", "proxy")),
                "Mount" to Column.Texts(listOf("/", "/", "/var/lib", "/var/lib", "/srv", "/")),
                "Used" to Column.Numbers(listOf(74.0, 81.0, 96.0, 31.0, 48.0, 52.0)),
                "Free" to Column.Numbers(listOf(26.0, 19.0, 4.0, 69.0, 1900.0, 15.0)),
            ),
        viewport = RANGE,
        isZoomed = false,
        isRangeApplicable = false,
        zone = UTC,
        snapshot = null,
        problem = null,
        time = DataTime(NOW),
    )

/** The tables in the grid of a dashboard. */
internal val TABLES: DashboardState.Content =
    WORKING.copy(
        rows =
            listOf(
                PanelRow(
                    key = "0",
                    title = null,
                    isCollapsed = false,
                    panels = listOf(LOAD_LINES, DISKS.copy(grid = DISKS.grid.copy(x = 12))),
                ),
            ),
        results = mapOf(LOAD_LINES.key to LOAD_LINES_RESULT, DISKS.key to DISKS_RESULT),
    )

internal fun tablePanel(
    title: String,
    vararg options: Pair<String, FieldOptions>,
): Panel {
    val panel =
        panel(
            key = title,
            title = title,
            grid = GridPosition(x = 0, y = 0, width = 12, height = 8),
            content = PanelContent.Table(hasHeader = true, sort = emptyList()),
        )
    val rules = options.map { (name, own) -> FieldRules.Override(FieldRules.Matcher.ByName(name), own) }
    return panel.copy(fields = panel.fields.copy(overrides = rules))
}

internal fun tableResult(vararg columns: Pair<String, Column>): PanelResult =
    PanelResult(ready().copy(data = PanelData(listOf(frameOf(*columns)), errors = emptyMap())))

internal fun frameOf(vararg columns: Pair<String, Column>): Frame {
    val fields =
        columns.map { (name, column) -> Field(name = name, labels = emptyMap(), displayName = null, column = column) }
    return Frame(refId = "A", name = null, fields = fields)
}
