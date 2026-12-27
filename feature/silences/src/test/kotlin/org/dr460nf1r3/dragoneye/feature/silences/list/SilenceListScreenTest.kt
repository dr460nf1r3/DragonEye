package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.silences.EXPIRED
import org.dr460nf1r3.dragoneye.feature.silences.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.silences.alert
import org.dr460nf1r3.dragoneye.feature.silences.silence
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class SilenceListScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val screens = ScreenEnvironment()
    private val opened = mutableListOf<String>()
    private var signIns = 0

    @Test
    fun `only an acknowledgement has the mark`() {
        screens.silences.silences += listOf(silence("one", comment = "ACK! I look at it"), silence("two"))
        show()

        compose.onAllNodesWithText("Acknowledgement").assertCountEquals(1)
        text("ACK! I look at it").assertIsDisplayed()
    }

    @Test
    fun `a silence ends with one tap and comes back with undo`() {
        screens.silences.silences += silence("one")
        show()

        text("End now").performClick()
        text("Expired").assertIsDisplayed()
        text("Undo").performClick()

        text("Active").assertIsDisplayed()
        assertEquals(1, screens.silences.silences.count { it.state == SilenceState.ACTIVE })
    }

    @Test
    fun `an extension over many alerts asks first`() {
        screens.silences.silences += silence("one")
        screens.source.alerts += List(12) { alert("DiskFull", instance = "node-$it") }
        show()

        text("Extend").performClick()
        text("4 hours").performClick()
        text("Silence 12 alerts?").assertIsDisplayed()
        text("Silence").performClick()

        compose.onNode(hasText("Silenced until", substring = true)).assertIsDisplayed()
        assertEquals(1, screens.silences.saved.size)
    }

    @Test
    fun `a viewer sees why nothing changed`() {
        screens.silences.silences += silence("one")
        show()
        screens.silences.error = StackError.Forbidden(null)

        text("End now").performClick()

        text("Not permitted. Your account does not have the role for this.").assertIsDisplayed()
        text("End now").assertIsDisplayed()
    }

    @Test
    fun `an expired silence can start again but not end`() {
        screens.silences.silences += EXPIRED
        show()

        compose.onNodeWithText("End now").assertDoesNotExist()
        text("Silence again").performClick()
        text("1 hour").performClick()

        text("Active").assertIsDisplayed()
    }

    @Test
    fun `a tap on a silence opens it, and the button opens an empty form`() {
        screens.silences.silences += silence("one")
        show()

        text("Maintenance one").performClick()
        compose.onNodeWithContentDescription("New silence").performClick()

        assertEquals(listOf("one", "new"), opened)
    }

    @Test
    fun `the last silence of a long list can be reached`() {
        screens.silences.silences += List(12) { silence("$it") } + EXPIRED
        show()

        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Maintenance old"))

        text("Silence again").assertIsDisplayed()
    }

    @Test
    fun `an ended session offers the login`() {
        screens.silences.error = StackError.SignedOut
        show()

        text("Sign in").performClick()

        assertEquals(1, signIns)
    }

    private fun show() {
        val viewModel = screens.list()
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                SilenceListRoute(
                    onOpen = { opened += it.value },
                    onCreate = { opened += "new" },
                    onSignIn = { signIns++ },
                    onBack = {},
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun text(text: String): SemanticsNodeInteraction = compose.onNodeWithText(text)
}
