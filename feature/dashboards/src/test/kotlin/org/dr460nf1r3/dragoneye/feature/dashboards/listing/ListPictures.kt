package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardScreen
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pictures that each list panel needs. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
abstract class ListPictures {
    /** The files start with it. */
    internal abstract val name: String

    /** They are on the dashboard one after the other. */
    internal abstract val panels: List<ListSample>

    @Test
    fun phone() = onDashboard("phone")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = onDashboard("dark")

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = onDashboard("large_font")

    @Test
    @Config(qualifiers = TABLET)
    fun grid() = onDashboard("grid-wide")

    private fun onDashboard(variant: String) =
        picture("${name}_$variant") {
            AtTime(NOW) { DashboardScreen(panels.toDashboard(), onBack = {}, onAction = {}) }
        }
}
