package org.dr460nf1r3.dragoneye.feature.dashboards

import org.dr460nf1r3.dragoneye.core.dashboard.model.BarChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Legend
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.PanelRow
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult

private val LEFT = GridPosition(x = 0, y = 0, width = 12, height = 8)
private val RIGHT = LEFT.copy(x = 12)

/** The space that each part of a server uses, as a donut. */
internal val DISK_USE: Panel =
    panel(
        key = "use",
        title = "Disk space by service",
        grid = LEFT,
        content =
            PieChartContent(
                reduce = LAST_VALUE.copy(isShowingAllValues = true),
                isDonut = true,
                labels = setOf(Part.PERCENT),
                legend = Legend(parts = setOf(Part.VALUE, Part.PERCENT)),
            ),
        options = FieldOptions(unit = "bytes"),
    )

internal val DISK_USE_RESULT: PanelResult =
    tableResult(
        "service" to Column.Texts(listOf("prometheus", "media", "home", "log", "cache")),
        "used" to Column.Numbers(listOf(52e9, 31e9, 18e9, 9e9, 4e9)),
    )

/** The answers of each service, next to its errors. */
internal val ANSWERS: Panel =
    panel(
        key = "answers",
        title = "Answers by service",
        grid = LEFT.copy(y = 8),
        content = BarChartContent(LegendOptions(isVisible = true, isTable = false, calculations = emptyList())),
    )

internal val ANSWERS_RESULT: PanelResult =
    tableResult(
        "service" to Column.Texts(listOf("grafana", "media", "relay", "home")),
        "answers" to Column.Numbers(listOf(420.0, 310.0, 190.0, 96.0)),
        "errors" to Column.Numbers(listOf(12.0, 45.0, 0.0, 8.0)),
    )

private val LOAD_LIMIT = listOf(Thresholds.Step(null, "green"), Thresholds.Step(80.0, "red"))

/** More hosts than a screen has space for. Two of them are above the limit. */
internal val HOST_LOAD: Panel =
    panel(
        key = "load",
        title = "Load of the hosts",
        grid = RIGHT.copy(y = 8),
        content = BarChartContent(LegendOptions(isVisible = false, isTable = false, calculations = emptyList())),
        options =
            FieldOptions(
                unit = "percent",
                color = FieldColor("thresholds", null),
                thresholds = Thresholds(Thresholds.Mode.ABSOLUTE, LOAD_LIMIT),
                graph = GraphStyle(thresholds = GraphStyle.ThresholdStyle.LINE),
            ),
    )

internal val HOST_LOAD_RESULT: PanelResult =
    tableResult(
        "host" to Column.Texts(List(20) { "node-${it + 1}.example.org" }),
        "load" to Column.Numbers(List(20) { 92.0 - it * 7 % 80 }),
    )

/** The panels with categories, in the grid of a dashboard. */
internal val CATEGORIES: DashboardState.Content =
    WORKING.copy(
        rows =
            listOf(
                PanelRow(
                    key = "0",
                    title = null,
                    isCollapsed = false,
                    panels = listOf(DISK_USE, CPU_CHART.copy(grid = RIGHT), ANSWERS, HOST_LOAD),
                ),
            ),
        results =
            WORKING.results +
                mapOf(
                    DISK_USE.key to DISK_USE_RESULT,
                    ANSWERS.key to ANSWERS_RESULT,
                    HOST_LOAD.key to HOST_LOAD_RESULT,
                ),
    )

internal fun tableResult(vararg columns: Pair<String, Column>): PanelResult {
    val fields =
        columns.map { (name, column) -> Field(name = name, labels = emptyMap(), displayName = null, column = column) }
    val frame = Frame(refId = "A", name = null, fields = fields)
    return PanelResult(ready().copy(data = PanelData(listOf(frame), errors = emptyMap())))
}
