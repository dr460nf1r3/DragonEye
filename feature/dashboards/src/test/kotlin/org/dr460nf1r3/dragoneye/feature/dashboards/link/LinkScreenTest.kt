package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyIsDefined
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Browser
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Dashboards
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.OneDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink.Target.Refused
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.feature.dashboards.LAST_3_HOURS
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardOnScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.resolved
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.screens.back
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
        val browser =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                DashboardOnScreen(viewModelOf = { viewModel }, onOpenDashboard = { opened += it })
            }
        }
        compose.settle()
    }

    @Test
    fun `another dashboard opens in the app`() {
        compose.tap("Disks")
        compose.tap("This one")

        assertEquals(listOf(OneDashboard("disks", START)), opened)
    }

    @Test
    fun `a page only opens after the user saw its whole address`() {
        compose.assertAsksForRunbook(opened)
        compose.onAllNodesWithText(RUNBOOK).assertCountEquals(0)
    }

    @Test
    fun `back closes the question without a page`() {
        compose.tap("Runbook")
        compose.back()

        assertEquals(emptyList<Any>(), opened)
        compose.onAllNodesWithText(RUNBOOK).assertCountEquals(0)
    }

    @Test
    fun `a link to several dashboards opens the chosen one and closes`() {
        screens.catalog.summaries += summary("network", title = "Network", tags = listOf("os"))
        compose.tap("Dashboards")

        compose.tap("Network")

        assertEquals(listOf(OneDashboard("network", START)), opened)
        compose.onAllNodesWithText("Network").assertCountEquals(0)
    }

    @Test
    fun `a link that the app does not open says so and does nothing`() {
        val row = keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange) and hasAnyDescendant(hasText("Runbook"))
        compose.onNode(row).performScrollToIndex(4)
        compose.onNodeWithText("Scan (not a web page)").performClick().assertIsNotEnabled()
        compose.settle()

        assertEquals(emptyList<Any>(), opened)
    }

    @Test
    fun `a link without a dashboard says so`() {
        compose.tap("Dashboards")

        compose.onNodeWithText("There is no other dashboard with these tags.").assertExists()
    }
}
