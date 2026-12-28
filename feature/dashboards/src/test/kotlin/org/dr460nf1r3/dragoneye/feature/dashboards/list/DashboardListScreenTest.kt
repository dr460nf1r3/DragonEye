package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.settle
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.feature.dashboards.summary
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class DashboardListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val screens =
        ScreenEnvironment().apply {
            catalog.summaries +=
                listOf(summary(uid = UID, title = "Node", isStarred = true), summary(uid = "mysql", title = "MySQL"))
        }
    private var opened: String? = null
    private val haptics = FeltHaptics()
    private var signIns = 0

    @Test
    fun `a search filters the list and survives a restart of the screen`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("sql")
        compose.settle()
        compose.onAllNodesWithText("Node").assertCountEquals(0)

        restoration.emulateSavedInstanceStateRestore()
        compose.settle()

        compose.onNodeWithText("sql").assertIsDisplayed()
        compose.onNodeWithText("MySQL").performClick()
        assertEquals("mysql", opened)
    }

    @Test
    fun `a search without a match says so`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("nothing")
        compose.settle()

        compose.onNodeWithText("No match").assertIsDisplayed()
    }

    @Test
    fun `the star button changes the star, and the user feels it`() {
        show()
        compose.onNodeWithContentDescription("Star MySQL").assertIsOff().performClick()
        compose.settle()

        compose
            .onAllNodesWithContentDescription("Star MySQL")
            .assertCountEquals(2)
            .onFirst()
            .assertIsOn()
            .performClick()
        assertEquals(listOf(HapticFeedbackType.ToggleOn, HapticFeedbackType.ToggleOff), haptics.felt)
    }

    @Test
    fun `a pull loads the list again`() {
        show()
        screens.catalog.summaries += summary(uid = "new", title = "New one")
        compose.onAllNodesWithText("Node").onFirst().performTouchInput { swipeDown(endY = bottom + 1500f) }
        compose.settle()

        compose.onNodeWithText("New one").assertIsDisplayed()
    }

    @Test
    fun `an ended session offers the login`() {
        screens.catalog.error = StackError.SignedOut
        show()
        compose.onNodeWithText("Sign in").performClick()

        assertEquals(1, signIns)
    }

    @Test
    fun `without a connection each dashboard shows the age of its data`() {
        val takenAt = NOW - Duration.ofMinutes(20)
        runBlocking {
            screens.snapshots.write(SAMPLE_PROFILE.id, snapshot(dashboard(title = "Node"), takenAt = takenAt))
        }
        show()
        screens.catalog.error = StackError.Unreachable
        compose.onAllNodesWithText("Node").onFirst().performTouchInput { swipeDown(endY = bottom + 1500f) }
        compose.settle()

        compose.onNodeWithText("Server not reachable").assertIsDisplayed()
        compose.onNodeWithText("20 minutes ago").assertIsDisplayed().performClick()
        assertEquals(UID, opened)
    }

    private fun show() {
        val viewModel = screens.list()
        restoration.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                    DashboardListRoute(
                        onOpen = { uid, _ -> opened = uid },
                        onOpenSettings = {},
                        onSignIn = { signIns++ },
                        viewModel = viewModel,
                    )
                }
            }
        }
        compose.settle()
    }
}
