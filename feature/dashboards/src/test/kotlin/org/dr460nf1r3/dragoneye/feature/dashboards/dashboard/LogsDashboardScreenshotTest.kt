package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.CPU_CHART
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.testing.fakes.sampleLogs
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A chart and a logs panel below it, as in the dashboard of a service. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LogsDashboardScreenshotTest {
    private val lines = PanelResult(PanelState.Ready(sampleLogs(RANGE.end), RANGE, RANGE.end))

    @Test
    fun phone() = screen("Dashboard_logs", lines)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Dashboard_logs_dark", lines)

    @Test
    @Config(fontScale = 2f)
    fun `large font`() = screen("Dashboard_logs_large_font", lines)

    @Test
    @Config(qualifiers = TABLET)
    fun `wide window`() = screen("Dashboard_logs_grid", lines)

    @Test
    fun error() =
        screen("Dashboard_logs_error", PanelResult(error = StackError.QueryFailed("parse error at line 1, col 5")))

    @Test
    fun `no lines`() {
        val nothing = PanelData(frames = emptyList(), errors = emptyMap())
        screen("Dashboard_logs_empty", PanelResult(PanelState.Ready(nothing, RANGE, RANGE.end)))
    }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = screen("Dashboard_logs_german", lines)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun `no Loki in German`() =
        screen(
            name = "Dashboard_logs_german_no_loki",
            result = PanelResult(),
            content = PanelContent.Unsupported("logs", PanelContent.Unsupported.Reason.NO_LOKI),
        )

    private fun screen(
        name: String,
        result: PanelResult,
        content: PanelContent = PanelContent.Logs(hasTime = true, isWrapped = true),
    ) = picture(name) {
        val logs =
            panel(
                key = "logs",
                title = "Grafana log",
                grid = GridPosition(x = 0, y = 0, width = 24, height = 8),
                content = content,
            )
        val row =
            PanelRow(
                key = "0",
                title = null,
                isCollapsed = false,
                panels = listOf(logs, CPU_CHART.copy(grid = CPU_CHART.grid.copy(y = 8, width = 24))),
            )
        val results = mapOf(logs.key to result, PanelKey("cpu") to PanelResult(ready("web-1", middle = 30.0)))
        AtTime(NOW) {
            DashboardScreen(
                state = WORKING.copy(title = "Grafana", variables = emptyList(), rows = listOf(row), results = results),
                onBack = {},
                onAction = {},
            )
        }
    }
}
