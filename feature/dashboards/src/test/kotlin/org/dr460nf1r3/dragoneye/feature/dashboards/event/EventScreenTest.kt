package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationDraft
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardEvents
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.ui.address.Address
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
import org.dr460nf1r3.dragoneye.core.ui.address.ServerAddress
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardRoute
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardViewModel
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.panelScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

/** The whole way of an annotation, from the finger to Grafana. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class EventScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val key = PanelKey("cpu")
    private val screens =
        ScreenEnvironment().apply {
            serve(ANNOTATED)
            viewer.panelStates.value = mapOf(key to ready())
            viewer.shownEvents.value = DashboardEvents(mapOf(key to listOf(OWN)), listOf(EventNotice.AlertsIncomplete))
        }
    private val haptics = FeltHaptics()
    private val opened = mutableListOf<Address>()

    @Test
    fun `a hold on the chart adds an annotation, and undo takes it back`() {
        showPanel()
        chart().performTouchInput { longClick(Offset(x = width * 0.6f, y = height * 0.3f)) }
        compose.settle()
        compose.onNodeWithText("Text").performTextInput("Restarted")
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.waitForIdle()

        assertEquals(
            "Restarted",
            screens.editor.annotations.values
                .single()
                .text,
        )
        compose.onNodeWithText("Annotation added").assertIsDisplayed()
        assertTrue("${haptics.felt}", HapticFeedbackType.Confirm in haptics.felt)
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()

        assertEquals(0, screens.editor.annotations.size)
        compose.onNodeWithText("Annotation deleted").assertIsDisplayed()
    }

    @Test
    fun `the dashboard shows the result of a chart that is closed, and undo works there`() {
        screens.editor.annotations[4] = AnnotationDraft(text = OWN.text, tags = OWN.tags, start = OWN.start, end = null)
        val viewModel = showDashboard()
        screens.shared().show(AnnotationNotice.Created(id = 4))
        compose.settle()

        compose.onNodeWithText("Annotation added").assertIsDisplayed()
        compose.onNodeWithText("Undo").performClick()
        compose.settle()

        assertEquals(0, screens.editor.annotations.size)
        assertEquals(AnnotationNotice.Deleted, viewModel.annotationResults.notice.value)
        compose.onNodeWithText("Annotation deleted").assertIsDisplayed()
    }

    @Test
    fun `a hold without the permission opens nothing`() {
        screens.serve(ANNOTATED.copy(annotationRights = AnnotationRights()))
        showPanel()
        chart().performTouchInput { longClick(Offset(x = width * 0.6f, y = height * 0.3f)) }
        compose.settle()

        compose.onNodeWithText("Add annotation").assertDoesNotExist()
    }

    @Test
    fun `the details show the author and open a link after a tap`() {
        showPanel()
        showDetails()

        compose.onNodeWithText("dragon").assertIsDisplayed()
        assertEquals(emptyList<Address>(), opened)
        compose.onNodeWithText("Restarted web-1", substring = true).performFirstLinkClick()
        assertEquals(listOf<Address>(ServerAddress("https://docs.example/runbook")), opened)
    }

    /** The list of the sheet is lazy, so all three alerts need the height for all three. */
    @Test
    @Config(qualifiers = "w400dp-h1200dp")
    fun `an alert whose start is not known never gets a wrong one`() {
        val unknown = FIRING.copy(isStartKnown = false)
        val ended =
            unknown.copy(end = NOW - Duration.ofMinutes(5), isActive = false, labels = mapOf("instance" to "db-1"))
        screens.viewer.shownEvents.value = DashboardEvents(mapOf(key to listOf(FIRING, unknown, ended)))
        showPanel()
        showDetails()

        compose.onAllNodesWithText("Since ", substring = true).assertCountEquals(3)
        compose.onAllNodesWithText("Since before", substring = true).assertCountEquals(2)
        compose.onAllNodesWithText(", still active at", substring = true).assertCountEquals(2)
        compose.onNodeWithText(", until", substring = true).assertExists()
    }

    @Test
    fun `the user confirms a deletion`() {
        screens.editor.annotations[1] = AnnotationDraft(text = OWN.text, tags = OWN.tags, start = OWN.start, end = null)
        showPanel()
        showDetails()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Delete this annotation?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertEquals(1, screens.editor.annotations.size)
    }

    @Test
    fun `the menu of a dashboard says that something is missing and has the switches`() {
        showDashboard()
        compose.onNodeWithContentDescription("More").performClick()
        compose
            .onNodeWithContentDescription("Some annotations or alert states are missing", useUnmergedTree = true)
            .assertIsDisplayed()
        compose.onNodeWithText("Annotations").performClick()
        compose.onNodeWithText("Alert states not complete").assertIsDisplayed()

        compose.onNodeWithText("Deployments").performClick()
        compose.settle()

        assertEquals(
            listOf(true, false),
            screens.viewer.eventRequests
                .last()
                .queries
                .map { it.isOn },
        )
    }

    /** Nothing is missing then, but the charts have annotations that the user did not choose. */
    @Test
    fun `the menu and the sheet say that an annotation query has no filter`() {
        screens.viewer.shownEvents.value = DashboardEvents(notices = listOf(EventNotice.Unfiltered("Deployments")))
        showDashboard()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithContentDescription("A filter is missing", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Annotations").performClick()

        compose.onNodeWithText("Deployments: A filter is missing").assertIsDisplayed()
        compose.onNodeWithText("The charts show more annotations than you chose.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a dashboard without a connection also says that an annotation query has no filter`() {
        val saved = snapshot(ANNOTATED).copy(eventNotices = listOf(EventNotice.Unfiltered("Deployments")))
        screens.viewer.opened = Outcome.Success(OpenDashboard.Snapshot(saved))
        showDashboard()
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Annotations").performClick()

        compose.onNodeWithText("Deployments: A filter is missing").assertIsDisplayed()
        compose.onNodeWithText("Alert states").assertDoesNotExist()
    }

    private fun chart() = compose.onNodeWithContentDescription("node-1", substring = true)

    private fun showDetails() {
        compose.runOnUiThread {
            val actions = chart().fetchSemanticsNode().config[SemanticsActions.CustomActions]
            actions.single { it.label == "Show annotations and alerts" }.action()
        }
        compose.settle()
    }

    private fun showDashboard(): DashboardViewModel {
        val viewModel = screens.dashboard()
        compose.setContent {
            Themed {
                DashboardRoute(
                    key = DashboardKey(UID),
                    onBack = {},
                    onOpenPanel = {},
                    onOpenDashboard = {},
                    onSignIn = {},
                    onUseList = {},
                    viewModel = viewModel,
                )
            }
        }
        compose.settle()
        return viewModel
    }

    private fun showPanel() {
        val viewModel = screens.panel(key.value)
        val screen = panelScreen(key, viewModel)
        compose.setContent {
            Themed(haptics = haptics) {
                CompositionLocalProvider(LocalUriHandler provides AddressOpener { opened += it }) {
                    screen()
                }
            }
        }
        compose.settle()
    }
}
