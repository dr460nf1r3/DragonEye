package org.dr460nf1r3.dragoneye.core.chart.event

import androidx.compose.material3.Text
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EventNameTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an annotation has the first line of its text as its name`() {
        show(annotation(0, text = "Restarted\nwith a new version"))

        compose.onNodeWithText("Restarted").assertIsDisplayed()
    }

    @Test
    fun `a name with HTML comes from another thread`() {
        show(annotation(0, text = "<b>Restarted</b> it"))

        compose.waitFor("the text has HTML") { compose.onAllNodes(hasText("Restarted it")).isShown() }
    }

    @Test
    fun `a title and the tags cannot change the direction of a sentence`() {
        show(annotation(0).copy(title = "x\u202Ey".repeat(100)))

        compose.onNodeWithText("xy".repeat(33) + "…").assertIsDisplayed()
    }

    @Test
    fun `the name of an alert has the same rule`() {
        show(alert(0, name = "Down\u202E"))

        compose.onNodeWithText("Down is firing").assertIsDisplayed()
    }

    private fun show(event: ChartEvent) {
        compose.setContent { Text(event.name()) }
    }

    private fun SemanticsNodeInteractionCollection.isShown() = fetchSemanticsNodes().isNotEmpty()
}
