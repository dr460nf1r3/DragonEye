package org.dr460nf1r3.dragoneye.feature.dashboards.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.CONTENT
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.SMALL_TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.TABLET
import org.dr460nf1r3.dragoneye.feature.dashboards.WORKING
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedChoice
import org.dr460nf1r3.dragoneye.feature.dashboards.link.LinkedDashboards
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class DashboardScreenScreenshotTest {
    @Test
    fun phone() = dashboardPicture("Dashboard_phone", CONTENT)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = dashboardPicture("Dashboard_dark", CONTENT)

    @Test
    @Config(qualifiers = SMALL_TABLET)
    fun twoColumns() = dashboardPicture("Dashboard_two_columns", CONTENT)

    @Test
    @Config(qualifiers = TABLET)
    fun grid() = dashboardPicture("Dashboard_grid", CONTENT)

    @Test
    fun working() = dashboardPicture("Dashboard_working", WORKING)

    @Test
    @Config(qualifiers = TABLET)
    fun workingGrid() = dashboardPicture("Dashboard_working_grid", WORKING)

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = dashboardPicture("Dashboard_large_font", CONTENT)

    @Test
    fun empty() =
        dashboardPicture(
            "Dashboard_empty",
            CONTENT.copy(rows = emptyList(), variables = emptyList(), links = emptyList()),
        )

    @Test
    fun error() = dashboardPicture("Dashboard_error", DashboardState.Failed(StackError.Unreachable))

    @Test
    fun signedOut() = dashboardPicture("Dashboard_signed_out", CONTENT.copy(problem = StackError.SignedOut))

    @Test
    fun snapshot() {
        val age = SnapshotAge(takenAt = NOW - Duration.ofMinutes(20), now = NOW)
        dashboardPicture(
            "Dashboard_snapshot",
            CONTENT.copy(snapshot = age, results = CONTENT.results - PanelKey("disk")),
        )
    }

    @Test
    fun linkedDashboards() =
        picture("Link_several") {
            val dashboards =
                listOf(summary("disks", title = "Disks", folder = "Linux"), summary("network", title = "Network"))
            LinkedChoice(LinkedDashboards.Found("Linux", dashboards, DashboardStart()), onOpen = {})
        }
}
