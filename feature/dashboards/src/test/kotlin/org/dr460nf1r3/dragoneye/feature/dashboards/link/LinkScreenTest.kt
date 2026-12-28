package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Dashboards
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardRoute
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard as sampleDashboard

private const val RUNBOOK = "https://docs.example/runbook"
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
            )
        screens.viewer.resolution = { source, _ -> Outcome.Success(resolved(source).copy(links = links)) }
        screens.serve(sampleDashboard())
        val viewModel = screens.dashboard()
        val browser =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                DragonEyeTheme(isMotionRemoved = true) {
                    DashboardRoute(
                        key = DashboardKey(UID),
                        onBack = {},
                        onOpenPanel = {},
                        onOpenDashboard = { opened += it },
                        onSignIn = {},
                        onUseList = {},
                        viewModel = viewModel,
                    )
                }
            }
        }
        compose.settle()
    }

    @Test
    fun `a page opens in the browser and a dashboard in the app`() {
        listOf("Runbook", "Disks", "This one").forEach { compose.onNodeWithText(it).performClick() }
        compose.settle()

        assertEquals(listOf(RUNBOOK, OneDashboard("disks", START)), opened)
    }

    @Test
    fun `a link to several dashboards opens the chosen one and closes`() {
        screens.catalog.summaries += summary("network", title = "Network", tags = listOf("os"))
        compose.onNodeWithText("Dashboards").performClick()
        compose.settle()

        compose.onNodeWithText("Network").performClick()
        compose.settle()

        assertEquals(listOf(OneDashboard("network", START)), opened)
        compose.onAllNodesWithText("Network").assertCountEquals(0)
    }

    @Test
    fun `a link without a dashboard says so`() {
        compose.onNodeWithText("Dashboards").performClick()
        compose.settle()

        compose.onNodeWithText("There is no other dashboard with these tags.").assertExists()
    }
}
