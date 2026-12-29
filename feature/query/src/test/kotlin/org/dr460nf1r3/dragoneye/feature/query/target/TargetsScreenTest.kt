package org.dr460nf1r3.dragoneye.feature.query.target

import android.os.Parcel
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget.Health
import org.dr460nf1r3.dragoneye.feature.query.listing.answered
import org.dr460nf1r3.dragoneye.feature.query.listing.open
import org.dr460nf1r3.dragoneye.feature.query.navigation.TargetsKey
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeTargetSource
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.feedConditions
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val REFUSED = "connection refused"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class TargetsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val restoration = StateRestorationTester(compose)
    private val source =
        FakeTargetSource().apply {
            targets += target(pool = "node", host = "web-1:9100")
            targets += target(pool = "node", host = "web-2:9100", error = REFUSED)
            targets += target(pool = "grafana", host = "grafana:3000")
        }
    private var signIns = 0

    @Test
    fun `a target that is down has its error in the row, and its pool has the numbers`() {
        show()

        compose.onNodeWithText(REFUSED).assertIsDisplayed()
        compose.onNodeWithContentDescription("Down").assertIsDisplayed()
        compose.onNodeWithText("1 of 2 up").assertIsDisplayed()
    }

    @Test
    fun `a chip shows only the targets of its state`() {
        show()
        compose.onNodeWithText("Down 1").assertTouchHeightIsEqualTo(48.dp).performClick()
        compose.answered()

        compose.onNodeWithText("Down 1").assertIsSelected()
        compose.onAllNodesWithText("web-1:9100").assertCountEquals(0)
        compose.onNodeWithText("web-2:9100").assertIsDisplayed()
    }

    @Test
    fun `the menu of the pools shows only the chosen one`() {
        show()
        compose.onNodeWithText("All pools").performClick()
        compose.onAllNodesWithText("grafana")[1].performClick()
        compose.answered()

        compose.onNodeWithText("grafana:3000").assertIsDisplayed()
        compose.onAllNodesWithText("web-1:9100").assertCountEquals(0)
    }

    @Test
    fun `a search without a result can be cleared together with its text`() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("no such target")
        compose.answered()
        compose.onNodeWithText("No target matches").assertIsDisplayed()

        compose.onNodeWithText("Clear the filters").performClick()
        compose.answered()
        compose.onNodeWithText("web-1:9100").assertIsDisplayed()
        compose.onAllNodesWithText("no such target").assertCountEquals(0)
    }

    @Test
    fun `a row opens with the labels, tells TalkBack so and survives a restart`() {
        show()
        compose.onNodeWithText("web-1:9100").performClick()
        compose.onNodeWithText("job: node").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("job: node").assertIsDisplayed()
        compose
            .onNode(hasText("web-1:9100", substring = true) and hasStateDescription("Expanded"))
            .assertIsDisplayed()
    }

    @Test
    fun `an error on a refresh stands above the old list`() {
        show()
        source.error = StackError.Unreachable
        compose.onNodeWithText("web-2:9100").performTouchInput { swipeDown(endY = bottom + 1500f) }
        compose.answered()

        compose.onNodeWithText("Server not reachable").assertIsDisplayed()
        compose.onAllNodesWithText("Saved", substring = true).assertCountEquals(2)
        compose.onNodeWithText("web-2:9100").assertIsDisplayed()
    }

    @Test
    fun `an ended session leads to the login`() {
        source.error = StackError.SignedOut
        show()

        compose.onNodeWithText("Sign in").performClick()
        assertEquals(1, signIns)
    }

    @Test
    fun `a list without targets says why`() {
        source.targets.clear()
        show()

        compose.onNodeWithText("No targets").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `Android can store the filter`() {
        val saved = SavedStateHandle()
        val key = TargetsKey(health = Health.DOWN)
        viewModel(key, saved).run {
            togglePool("node")
            search("web")
        }
        val parcel = Parcel.obtain()
        parcel.writeBundle(saved.savedStateProvider().saveState())
        parcel.setDataPosition(0)
        val state = parcel.readBundle(javaClass.classLoader)
        parcel.recycle()

        show(TargetsKey(), SavedStateHandle.createHandle(restoredState = state, defaultState = null))
        compose.onNodeWithText("Down 1").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("web")
        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and hasText("node"))
            .assertIsSelected()
    }

    private fun viewModel(
        key: TargetsKey,
        saved: SavedStateHandle,
    ) = TargetsViewModel(
        key = key,
        saved = saved,
        own = FakeProfileStore(SAMPLE_PROFILE).own(),
        source = source,
        conditions = feedConditions(MovedClock()),
    )

    private fun show(
        key: TargetsKey = TargetsKey(),
        saved: SavedStateHandle = SavedStateHandle(),
    ) {
        val viewModel = viewModel(key, saved)
        compose.open(restoration) {
            TargetsRoute(key = key, viewModel = viewModel, onBack = {}, onSignIn = { signIns++ })
        }
    }
}
