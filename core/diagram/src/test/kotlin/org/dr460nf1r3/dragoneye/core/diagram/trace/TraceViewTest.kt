package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.DiagramInput
import org.dr460nf1r3.dragoneye.core.diagram.LargePanelDiagram
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.core.diagram.scrollFrom
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1600dp-mdpi")
class TraceViewTest {
    @get:Rule
    val compose = createComposeRule()

    private val input =
        DiagramInput(
            panel = panelOf(TracesContent),
            data = dataOf(purchase()),
            zone = ZoneOffset.UTC,
            files = SampleFiles(),
        )

    @Test
    fun `a row has its service, its operation, its duration, its level and its error`() {
        show()

        val row = hasText("payment") and hasText("charge") and hasText("150\u00a0ms") and hasStateDescription("Level 3")
        compose.onNode(row and hasContentDescription("Error")).assertIsDisplayed()
        compose.onNode(hasText("checkout") and hasContentDescription("Error")).assertDoesNotExist()
    }

    @Test
    fun `the spans below a span can be hidden`() {
        show()

        compose.onNodeWithContentDescription("Hide the spans below reserve").performClick()

        waitUntilGone("lock rows")
        compose.onNodeWithText("reserve").assertIsDisplayed()
        compose.onNodeWithContentDescription("Show the spans below reserve").performClick()
        compose.waitUntil { compose.onAllNodes(hasText("lock rows")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `a tap shows the details of a span`() {
        show()

        compose.onNodeWithText("charge").performClick()

        listOf(
            "ERROR",
            "client",
            "230\u00a0ms after the start",
            "https://pay.example.com/v1/charge?cart=8231",
            "exception.message",
            "4.2.0",
        ).forEach { compose.onNodeWithText(it, substring = true).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun `the search finds a text in the attributes`() {
        show()

        compose.onNode(hasSetTextAction()).performTextInput("8231")
        waitUntilGone("checkout")
        compose.onNodeWithText("charge").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextInput("?")
        waitUntilGone("charge")
        compose.onNodeWithText("No span has this text.").assertIsDisplayed()
    }

    @Test
    fun `a dashboard scrolls with a finger on the panel`() {
        val place = compose.scrollFrom(input, "Trace “gateway")

        assertTrue("$place", place > 100)
    }

    private fun show() {
        compose.setContent { Themed { LargePanelDiagram(input) } }
        waitForTrace()
    }

    private fun waitForTrace() {
        compose.waitUntil {
            compose.onAllNodes(hasContentDescription("Calculating the chart")).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun waitUntilGone(text: String) {
        compose.waitUntil { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }
    }
}
