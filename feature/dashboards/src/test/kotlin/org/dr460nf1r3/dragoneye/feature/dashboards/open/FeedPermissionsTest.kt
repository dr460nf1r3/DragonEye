package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val HOST = "feed.example.org"

class FeedPermissionsTest {
    @get:Rule
    val main = MainDispatcher()

    private val other = SAMPLE_PROFILE.copy(id = ProfileId("work"))
    private val profiles = FakeProfileStore(SAMPLE_PROFILE.copy(feedHosts = setOf("example.org")), other)
    private val source = dashboard(row(panel(key = "news")))
    private val screens = ScreenEnvironment(profiles).apply { serve(source) }
    private val viewer = screens.viewer

    @Test
    fun `the dashboard permits a host only for its own profile and asks again`() =
        runTest {
            val viewModel = screens.dashboard()
            show(viewModel.state)
            viewModel.showPanel(PanelKey("news"), width = 300)
            settle()

            val before = viewer.views.size
            viewModel.permitFeed(HOST)
            settle()

            assertEquals(listOf(setOf("example.org", HOST), emptySet()), hosts())
            assertEquals(before + 1, viewer.views.size)
            assertEquals("The dashboard itself did not change", 1, viewer.earlierResolutions.size)
        }

    @Test
    fun `the full screen permits a host and asks again`() =
        runTest {
            val viewModel = screens.panel("news")
            show(viewModel.state)
            viewModel.measure(pixels = 1000)
            settle()

            val before = viewer.views.size
            viewModel.permitFeed(HOST)
            settle()

            assertEquals(setOf("example.org", HOST), hosts().first())
            assertEquals(before + 1, viewer.views.size)
        }

    private suspend fun hosts() = profiles.profiles.first().map { it.feedHosts }
}
