package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ANSWERS
import org.dr460nf1r3.dragoneye.feature.dashboards.ANSWERS_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.CATEGORIES
import org.dr460nf1r3.dragoneye.feature.dashboards.DISKS
import org.dr460nf1r3.dragoneye.feature.dashboards.DISKS_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.DISK_USE
import org.dr460nf1r3.dragoneye.feature.dashboards.DISK_USE_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.HOST_LOAD
import org.dr460nf1r3.dragoneye.feature.dashboards.HOST_LOAD_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.LOAD_LINES
import org.dr460nf1r3.dragoneye.feature.dashboards.LOAD_LINES_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLES
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.dashboardPicture
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class CategoryPanelsScreenshotTest {
    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun pieChart() = screen("Panel_pie", DISK_USE, DISK_USE_RESULT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun barChart() = screen("Panel_bars", ANSWERS, ANSWERS_RESULT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun barChartWithRows() = screen("Panel_bars_hosts", HOST_LOAD, HOST_LOAD_RESULT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun tableWithLines() = screen("Panel_table_lines", LOAD_LINES, LOAD_LINES_RESULT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun tableWithTables() = screen("Panel_table_disks", DISKS, DISKS_RESULT)

    @Test
    fun dashboard() = dashboard("Dashboard_categories", CATEGORIES)

    @Test
    @Config(qualifiers = TABLET)
    fun dashboardGrid() = dashboard("Dashboard_categories_grid", CATEGORIES)

    @Test
    fun tables() = dashboard("Dashboard_tables", TABLES)

    @Test
    @Config(qualifiers = TABLET)
    fun tablesGrid() = dashboard("Dashboard_tables_grid", TABLES)

    private fun dashboard(
        name: String,
        content: DashboardState.Content,
    ) = dashboardPicture(name, content)

    private fun screen(
        name: String,
        panel: Panel,
        result: PanelResult,
    ) = picture(name) {
        val content =
            FullScreenPanelState.Content(
                panel = panel,
                result = result,
                viewport = RANGE,
                isZoomed = false,
                isRangeApplicable = false,
                zone = UTC,
                snapshot = null,
                problem = null,
            )
        AtTime(NOW) { FullScreenPanelScreen(content, onAction = {}) }
    }
}
