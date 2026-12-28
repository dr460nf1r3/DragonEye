package org.dr460nf1r3.dragoneye.feature.dashboards

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Legend
import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part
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

/** The panels with categories, in the grid of a dashboard. */
internal val CATEGORIES: DashboardState.Content =
    WORKING.copy(
        rows =
            listOf(
                PanelRow(
                    key = "0",
                    title = null,
                    isCollapsed = false,
                    panels = listOf(DISK_USE, CPU_CHART.copy(grid = RIGHT)),
                ),
            ),
        results = WORKING.results + mapOf(DISK_USE.key to DISK_USE_RESULT),
    )

internal fun tableResult(vararg columns: Pair<String, Column>): PanelResult {
    val fields =
        columns.map { (name, column) -> Field(name = name, labels = emptyMap(), displayName = null, column = column) }
    val frame = Frame(refId = "A", name = null, fields = fields)
    return PanelResult(ready().copy(data = PanelData(listOf(frame), errors = emptyMap())))
}
