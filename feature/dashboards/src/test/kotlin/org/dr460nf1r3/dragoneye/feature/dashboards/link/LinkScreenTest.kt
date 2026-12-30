package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Dashboards
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Refused
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardOnScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.tap
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard as sampleDashboard

private val START = DashboardStart(LAST_3_HOURS)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class LinkScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screens = ScreenEnvironment()
    private val opened = mutableListOf<Any>()

    @Before
    fun open() {
        val links =
            listOf(
                ResolvedLink("Runbook", Browser(RUNBOOK)),
                ResolvedLink("Disks", OneDashboard("disks", START)),
                ResolvedLink("", Dashboards(listOf("os"), START)),
                ResolvedLink("This one", OneDashboard(UID, START)),
                ResolvedLink("Scan", Refused("intent://scan")),
            )
        screens.viewer.resolution = { source, _ -> Outcome.Success(resolved(source).copy(links = links)) }
        screens.serve(sampleDashboard())
        val viewModel = screens.dashboard()
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides AddressOpener { opened += it }) {
                DashboardOnScreen(viewModelOf = { viewModel }, onOpenDashboard = { opened += it })
            }
        }
        compose.settle()
    }

    @Test
    fun `another dashboard opens in the app`() {
        openLink("Disks")
        openLink("This one")

        assertEquals(listOf(OneDashboard("disks", START)), opened)
        compose.onAllNodesWithText("Runbook").assertCountEquals(0)
    }

    @Test
    fun `a page gives its address to the confirmation`() {
        openLink("Runbook")

        assertEquals(listOf<Any>(ServerAddress(RUNBOOK)), opened)
    }

    @Test
    fun `a link to several dashboards opens the chosen one and closes`() {
        screens.catalog.summaries += summary("network", title = "Network", tags = listOf("os"))
        openLink("Dashboards")

        compose.tap("Network")

        assertEquals(listOf(OneDashboard("network", START)), opened)
        compose.onAllNodesWithText("Network").assertCountEquals(0)
    }

    @Test
    fun `a link that the app does not open says why and does nothing`() {
        openLink("Scan")

        compose.onNodeWithText("Scan").assertIsNotEnabled()
        compose.onNodeWithText("this is not a web address: intent://scan", substring = true).assertIsDisplayed()
        assertEquals(emptyList<Any>(), opened)
    }

    @Test
    fun `a link without a dashboard says so`() {
        openLink("Dashboards")

        compose.onNodeWithText("There is no other dashboard with these tags.").assertExists()
    }

    private fun openLink(name: String) {
        compose.tap("Links")
        compose.tap(name)
    }
}
