package org.dr460nf1r3.dragoneye.shell

import androidx.compose.material3.Surface
import org.dr460nf1r3.dragoneye.captureThemed
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavigationFrameScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h500dp-notnight")
    fun `bar in a narrow window`() = capture("NavigationFrame_bar_light", isWide = false)

    @Test
    @Config(qualifiers = "w800dp-h500dp-night")
    fun `rail in a wide window`() = capture("NavigationFrame_rail_dark", isWide = true)

    private fun capture(
        name: String,
        isWide: Boolean,
    ) = captureThemed(name) {
        NavigationFrame(
            destinations = Destinations.forProfile(hasLogs = true),
            place = Place(DashboardListKey, isOnTop = true),
            isWide = isWide,
            onSelect = {},
        ) {
            Surface { EmptyState(title = "Content", explanation = "The screen of the destination") }
        }
    }
}
