package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.feature.dashboards.CATEGORIES
import org.dr460nf1r3.dragoneye.feature.dashboards.DISK_USE
import org.dr460nf1r3.dragoneye.feature.dashboards.DISK_USE_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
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
    fun pieChart() = screen("Panel_pie", DISK_USE, DISK_USE_RESULT)

    @Test
    fun dashboard() = dashboard("Dashboard_categories")

    @Test
    @Config(qualifiers = TABLET)
    fun dashboardGrid() = dashboard("Dashboard_categories_grid")

    private fun dashboard(name: String) = picture(name) { DashboardScreen(CATEGORIES, onBack = {}, onAction = {}) }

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
        FullScreenPanelScreen(content, onAction = {})
    }
}
