package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class EventDetailsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `only the events on the screen are there, and the end of the list says how many are missing`() {
        val events = List(100) { ShownEvent(OWN.copy(text = "Note $it"), isEditable = true, isDeletable = true) }
        show(EventSheet.Details(events, hidden = 4_901))

        val headings = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        val composed = compose.onAllNodes(headings).fetchSemanticsNodes().size
        assertTrue("$composed events at once", composed < 20)
        val notice = hasText("4,901 more", substring = true)
        compose.onNode(hasScrollAction()).performScrollToNode(notice)
        compose.onNode(notice).assertIsDisplayed()
    }

    @Test
    fun `each tag stands for itself, and TalkBack reads them after their name`() {
        show(EventSheet.Details(listOf(ShownEvent(OWN, isEditable = false, isDeletable = false)), hidden = 0))

        compose.onNode(hasText("Tags") and hasText("deploy") and hasText("web")).assertIsDisplayed()
    }

    private fun show(details: EventSheet.Details) =
        compose.setContent {
            Themed { EventDetails(details = details, zone = UTC, onSignIn = {}, onAction = {}, onClose = {}) }
        }
}
