package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelExpression
import org.dr460nf1r3.dragoneye.feature.dashboards.CHECKS
import org.dr460nf1r3.dragoneye.feature.dashboards.CHECK_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.DISTRIBUTIONS
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.LATENCY
import org.dr460nf1r3.dragoneye.feature.dashboards.LATENCY_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.REQUESTS
import org.dr460nf1r3.dragoneye.feature.dashboards.REQUEST_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelState
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A dashboard with the types of distributions, and each of them in full screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class DistributionScreenshotTest {
    private val query = PanelExpression(refId = "A", expression = "up", isGraph = true, window = LAST_3_HOURS)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun phone() = dashboard("Dashboard_distributions")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun germanAndDark() = dashboard("Dashboard_distributions_german")

    @Test
    @Config(qualifiers = TABLET)
    fun grid() = dashboard("Dashboard_distributions_grid")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun statusHistory() = fullScreen("Panel_status_history", CHECKS, CHECK_RESULT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun histogram() = fullScreen("Panel_histogram", LATENCY, LATENCY_RESULT)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun heatmap() = fullScreen("Panel_heatmap", REQUESTS, REQUEST_RESULT)

    private fun dashboard(name: String) = distribution(name) { DashboardAtNow(DISTRIBUTIONS) }

    private fun fullScreen(
        name: String,
        panel: Panel,
        result: PanelResult,
    ) = distribution(name) {
        AtTime(NOW) {
            FullScreenPanelScreen(
                FullScreenPanelState.Content(
                    panel = panel,
                    result = result,
                    viewport = RANGE,
                    isZoomed = false,
                    isRangeApplicable = false,
                    zone = UTC,
                    snapshot = null,
                    problem = null,
                    queries = listOf(query),
                ),
                onAction = {},
            )
        }
    }

    private fun distribution(
        name: String,
        content: @Composable () -> Unit,
    ) = picture(name) { CompositionLocalProvider(LocalInspectionMode provides true, content = content) }
}
