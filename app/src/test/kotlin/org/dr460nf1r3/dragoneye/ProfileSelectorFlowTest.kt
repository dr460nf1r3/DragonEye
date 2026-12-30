package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TYPED = "node"
private val UNREACHABLE = hasText("Server not reachable")

private val NO_DASHBOARD = hasText("Choose a dashboard")
private val DASHBOARD = hasText("Node overview") and hasClickAction()

/** The user changes the profile on the start screen, in the real activity. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w900dp-h800dp")
class ProfileSelectorFlowTest : LocalGrafanaRules() {
    @Test
    fun `a choice closes the screens of a stack that does not answer`() {
        val home = grafana.profile("Homelab")
        app.save(home, grafana.profile("Club"))
        app.signIn(home)
        app.waitFor(DASHBOARD, "the list does not load")
        compose.onNode(hasSetTextAction()).performTextInput(TYPED)

        grafana.stop()
        compose.onAllNodes(DASHBOARD).onFirst().performClick()
        app.waitFor(UNREACHABLE, "the stack still answers")
        compose.onNode(NO_DASHBOARD).assertDoesNotExist()
        choose(from = "Homelab", to = "Club")

        app.waitFor(SIGNED_OUT, "the list of the other profile does not open")
        compose.onNode(NO_DASHBOARD).assertIsDisplayed()
        compose.onNode(hasText(TYPED)).assertDoesNotExist()

        choose(from = "Club", to = "Homelab")
        app.waitFor(DASHBOARD, "the phone does not show the list that it kept")
        app.waitFor(UNREACHABLE, "the list does not say that the stack does not answer")
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
        compose.onNode(hasText(TYPED)).assertDoesNotExist()
    }

    private fun choose(
        from: String,
        to: String,
    ) {
        app.waitFor(hasText(from) and hasClickAction(), "there is no button with $from")
        compose.onNode(hasText(from) and hasClickAction()).performClick()
        compose.onNode(hasText(to) and hasClickAction()).performClick()
        app.waitFor(hasText(to) and hasClickAction(), "the button does not show $to")
    }
}
