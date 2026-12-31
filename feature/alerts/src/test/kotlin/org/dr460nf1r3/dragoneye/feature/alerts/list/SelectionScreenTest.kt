package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeRight
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.AlertBench
import org.dr460nf1r3.dragoneye.feature.alerts.SIGNED_IN
import org.dr460nf1r3.dragoneye.feature.alerts.WORK
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.feature.alerts.silencedBy
import org.dr460nf1r3.dragoneye.testing.screens.BackGesture
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val WEB = "web-1 does not answer"
private const val OTHER_WEB = "web-2 does not answer"
private const val DISK = "db-1 does not answer"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class SelectionScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var bench =
        AlertBench(alert(instance = "web-1"), alert(instance = "web-2"), alert(name = "DiskFull", instance = "db-1"))
    private val opened = mutableListOf<Fingerprint>()
    private var backs = 0
    private lateinit var back: BackGesture

    @Test
    fun `touch and hold starts the selection, a tap changes it, and the last one ends it`() {
        show()
        hold(WEB)
        compose.onNodeWithText("1 selected").assertIsDisplayed()

        compose.onNodeWithText(DISK).performClick().assertIsOn()
        compose.onNodeWithText("2 selected").assertIsDisplayed()

        compose.onNodeWithText(DISK).performClick().assertIsOff()
        compose.onNodeWithText(WEB).performClick()
        compose.onNodeWithText("Alerts").assertIsDisplayed()
        assertEquals("no tap opens an alert", emptyList<Fingerprint>(), opened)

        compose.onNodeWithText(WEB).performClick()
        assertEquals(listOf(alert(instance = "web-1").fingerprint), opened)
    }

    @Test
    fun `the heading selects its group, and all alerts have one button`() {
        show()
        hold(WEB)
        val heading = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox) and hasText("InstanceDown")
        compose.onNode(heading).assert(hasState(ToggleableState.Indeterminate)).performClick()
        compose.onNodeWithText(OTHER_WEB).assertIsOn()
        compose.onNodeWithText(DISK).assertIsOff()

        compose.onNodeWithText("Select all").performClick().assertIsNotEnabled()
        compose.onNodeWithText("3 selected").assertIsDisplayed()

        compose.onNode(heading).performClick().assertIsOff()
        compose.onNodeWithText("1 selected").assertIsDisplayed()
    }

    @Test
    fun `back and the close button only end the selection`() {
        show()
        val ends =
            listOf<() -> Unit>(
                { compose.runOnUiThread { back.finish() } },
                { compose.onNodeWithContentDescription("Close").performClick() },
            )
        ends.forEach { end ->
            hold(WEB)
            end()
            compose.settle()
            compose.onNodeWithText("Alerts").assertIsDisplayed()
            compose.onNodeWithText("Select all").assertDoesNotExist()
        }
        assertEquals(0, backs)
    }

    @Test
    fun `the toolbar acknowledges the selection with one message and one undo`() {
        show()
        hold(WEB)
        compose.onNodeWithText(DISK).performClick()

        compose.onNodeWithText("Acknowledge").performClick()
        compose.settle()

        assertEquals(2, bench.silences.saved.size)
        compose.onNodeWithText("2 alerts acknowledged until", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Alerts").assertIsDisplayed()

        compose.onNodeWithText("Undo").performClick()
        compose.settle()
        compose.onNodeWithText("Undone").assertIsDisplayed()
    }

    @Test
    fun `the message says how many alerts failed, and they stay selected`() {
        bench = AlertBench(alert(), others = listOf(WORK))
        bench.sessions.setState(WORK.id, SIGNED_IN)
        bench.serverOf(WORK).source.alerts += listOf(alert(), alert(instance = "web-2"))
        bench.serverOf(WORK).silences.error = StackError.Unreachable
        show()
        compose.onAllNodesWithText(WEB).onLast().performTouchInput { longClick() }
        compose.onNodeWithText("Select all").performClick()

        compose.onNodeWithText("Acknowledge").performClick()
        compose.settle()

        compose
            .onNodeWithText("The action failed for 2 alerts, which stay selected", substring = true)
            .assertIsDisplayed()
        compose.onNodeWithText("2 selected").assertIsDisplayed()
        compose.onNodeWithText("Undo").assertIsDisplayed()
    }

    @Test
    fun `one sheet silences the selection`() {
        show()
        hold(WEB)
        compose.onNodeWithText(DISK).performClick()

        compose.onNodeWithText("Silence").performClick()
        compose.settle()
        compose.onNodeWithText("Silence 2 alerts").assertIsDisplayed()
        compose.onNodeWithText("Edit all fields").assertDoesNotExist()
        compose.onNodeWithText("Silence until", substring = true).performScrollTo().performClick()
        compose.settle()

        assertEquals(2, bench.silences.saved.size)
        compose.onNodeWithText("2 alerts silenced until", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an alert that is already silenced can get another silence, but no acknowledgement`() {
        bench.silences.silences += silence()
        bench.source.alerts[0] = bench.source.alerts[0].silencedBy(silence())
        show()
        hold(WEB)

        compose.onNodeWithText("Acknowledge").assertIsNotEnabled()
        compose.onNodeWithText("Silence").assertIsEnabled()
    }

    @Test
    fun `a swipe does nothing while alerts are selected`() {
        show()
        hold(WEB)

        compose.onNodeWithText(DISK).performTouchInput { swipeRight() }
        compose.settle()

        assertEquals(0, bench.silences.saved.size)
        val node = compose.onNodeWithText(DISK).fetchSemanticsNode()
        assertEquals(emptyList<Any>(), node.config[SemanticsActions.CustomActions])
    }

    @Test
    fun `TalkBack names the long touch and reads the state of a row`() {
        show()
        val hold = compose.onNodeWithText(WEB).fetchSemanticsNode().config[SemanticsActions.OnLongClick]
        assertEquals("Select", hold.label)

        compose.onNodeWithText(WEB).performSemanticsAction(SemanticsActions.OnLongClick)

        compose
            .onNodeWithText(WEB)
            .assertIsOn()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        compose.onNodeWithText("1 selected").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun `a keyboard selects with a long press of enter and keeps its place`() {
        show(input = WithoutTouch)
        compose.onNodeWithText(WEB).requestFocus()
        compose.onNodeWithText(WEB).performKeyInput {
            keyDown(Key.Enter)
            advanceEventTime(LONG_PRESS)
            keyUp(Key.Enter)
        }
        compose.settle()
        compose.onNodeWithText(WEB).assertIsOn().assertIsFocused()

        compose.onNodeWithText(WEB).performKeyInput { pressKey(Key.Enter) }
        compose.settle()
        compose.onNodeWithText("Select all").assertDoesNotExist()
        compose.onNodeWithText(WEB).assertIsFocused()
        assertFalse("Enter opened the alert", opened.isNotEmpty())
    }

    private fun hold(text: String) {
        compose.onNodeWithText(text).performTouchInput { longClick() }
        compose.settle()
    }

    private fun show(input: InputModeManager? = null) {
        val viewModel = bench.list()
        compose.show {
            back = BackGesture(checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher)
            CompositionLocalProvider(LocalInputModeManager provides (input ?: LocalInputModeManager.current)) {
                AlertListRoute(
                    key = AlertListKey(),
                    onBack = { backs++ },
                    links = AlertLinks(onOpenAlert = { _, alert -> opened += alert }),
                    viewModel = viewModel,
                )
            }
        }
    }

    /** A row only takes the focus while nobody touches the screen. */
    private object WithoutTouch : InputModeManager {
        override val inputMode = InputMode.Keyboard

        override fun requestInputMode(inputMode: InputMode) = inputMode == InputMode.Keyboard
    }

    private companion object {
        const val LONG_PRESS = 1_000L

        fun hasState(state: ToggleableState) = SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, state)
    }
}
