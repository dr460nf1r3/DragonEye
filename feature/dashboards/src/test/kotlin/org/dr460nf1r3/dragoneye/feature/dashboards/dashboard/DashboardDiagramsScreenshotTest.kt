package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DashboardDiagramsScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = TABLET)
    fun grid() = screen("Dashboard_diagrams_grid")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun phone() = screen("Dashboard_diagrams_phone")

    private fun screen(name: String) {
        compose.setContent { Themed { AtTime(NOW) { DashboardScreen(DIAGRAMS, onBack = {}, onAction = {}) } } }
        compose.awaitCalculation()
        compose.windowPicture(name)
    }
}
