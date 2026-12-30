package org.dr460nf1r3.dragoneye.feature.logs.screen

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties.LiveRegion
import androidx.compose.ui.test.SemanticsMatcher.Companion.expectValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.feature.logs.openState
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

private const val NARROW = "w360dp-h1200dp-xhdpi"
private const val NARROW_GERMAN = "de-rDE-$NARROW"
private val RATES = listOf(0.0, 0.4, 1.0, 3.2, 1_240.0, 123_456.0)
private val STATES =
    listOf(LiveState(Phase.CONNECTING), LiveState(Phase.NO_NETWORK), LiveState(Phase.OPEN)) +
        RATES.map { LiveState(phase = Phase.OPEN, rate = it) }

/** The text of the status changes several times per second, so it must not move the screen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = NARROW)
class LiveStatusTest {
    @get:Rule
    val compose = createComposeRule()

    private var live by mutableStateOf(LiveState(Phase.CONNECTING))

    @Test
    fun `no text of the status moves the screen, and it is next to the period`() = staysNextTo("Last 1 hour")

    @Test
    @Config(qualifiers = NARROW_GERMAN)
    fun `no German text of the status moves the screen, and it is next to the period`() = staysNextTo("Letzte 1 Stunde")

    @Test
    @Config(fontScale = 1.3f)
    fun `no text of the status moves the screen with a larger font`() = staysInPlace()

    @Test
    @Config(fontScale = 2f)
    fun `no text of the status moves the screen with the largest font`() = staysInPlace()

    @Test
    @Config(qualifiers = NARROW_GERMAN, fontScale = 1.3f)
    fun `no German text of the status moves the screen with a larger font`() = staysInPlace()

    @Test
    @Config(qualifiers = NARROW_GERMAN, fontScale = 2f)
    fun `no German text of the status moves the screen with the largest font`() = staysInPlace()

    @Test
    fun `TalkBack gets the full words and does not announce a new rate`() {
        show()
        change(LiveState(Phase.NO_NETWORK))
        compose.onNodeWithContentDescription("Waiting for the network").assert(ANNOUNCED)

        change(LiveState(phase = Phase.OPEN, rate = 0.0))
        compose.onNodeWithText("Live").assert(ANNOUNCED)
        compose.onNodeWithContentDescription("no new lines").assertIsDisplayed().assert(!ANNOUNCED)
        change(LiveState(phase = Phase.OPEN, rate = 0.4))
        compose.onNodeWithContentDescription("less than 1 line per second").assert(!ANNOUNCED)
        change(LiveState(phase = Phase.OPEN, rate = 3.2))
        compose.onNodeWithContentDescription("3 lines per second").assert(!ANNOUNCED)
    }

    private fun staysNextTo(text: String) {
        staysInPlace()
        val period = compose.onNodeWithText(text).getBoundsInRoot()
        val status = status().getBoundsInRoot()
        assertTrue("$status is not next to $period", status.top < period.bottom && period.top < status.bottom)
    }

    private fun staysInPlace() {
        show()
        val places =
            STATES.associateWith { state ->
                change(state)
                assertFalse("the state is cut: $state", status().isCut())
                place()
            }

        assertEquals(STATES.associateWith { places.values.first() }, places)
    }

    private fun place(): List<Dp> {
        val status = status().getBoundsInRoot()
        val below = compose.onNodeWithText("upstream timed out", substring = true).getBoundsInRoot()
        return listOf(status.left, status.top, status.bottom, below.top)
    }

    private fun status() = compose.onNode(ANNOUNCED)

    private fun SemanticsNodeInteraction.isCut(): Boolean {
        val results = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(results)) }
        return results.single().let { it.lineCount > 1 || it.isLineEllipsized(0) }
    }

    private fun change(state: LiveState) {
        live = state
        compose.waitForIdle()
    }

    private fun show() {
        val text = TextFieldState()
        compose.setContent {
            Themed {
                LogsScreen(state = openState(live = live), text = text, zone = ZoneOffset.UTC, actions = LogsActions())
            }
        }
    }

    private companion object {
        val ANNOUNCED = expectValue(LiveRegion, LiveRegionMode.Polite)
    }
}
