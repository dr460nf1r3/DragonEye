package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.TracesContent
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.shopProfile
import org.dr460nf1r3.dragoneye.core.diagram.trace.purchase
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

/** A card that has no space for all of its rows says so. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SmallListsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a trace says how many spans it hides and that one of them has an error`() {
        show(TracesContent, purchase(), height = 200.dp)

        lineWith(", 1 error").assertInCard()
        compose.onNodeWithText("POST /checkout", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a card that is lower than a row is not empty`() {
        show(TracesContent, purchase(), height = 24.dp)

        compose.onNodeWithText("+11 more, 1 error", useUnmergedTree = true).assertInCard()
    }

    @Test
    fun `a trace with space for all spans does not say more`() {
        show(TracesContent, purchase(), height = 780.dp)

        compose.onNodeWithText("lock rows", useUnmergedTree = true).assertIsDisplayed()
        lineWith(" more").assertDoesNotExist()
    }

    @Test
    fun `a flame graph says how many levels it hides`() {
        show(FlameGraphContent(isGraphOnly = false), shopProfile(), height = 80.dp)

        lineWith(" more").assertInCard()
    }

    private fun lineWith(text: String) = compose.onNodeWithText(text, substring = true, useUnmergedTree = true)

    private fun SemanticsNodeInteraction.assertInCard() {
        val (line, card) = listOf(assertIsDisplayed(), compose.onRoot()).map { it.getUnclippedBoundsInRoot() }
        assertTrue("$line in $card", line.bottom <= card.bottom)
    }

    private fun show(
        content: PanelContent.Diagram,
        frame: Frame,
        height: Dp,
    ) {
        compose.setContent {
            Themed {
                Box(Modifier.size(width = 360.dp, height = height)) {
                    PanelDiagram(
                        DiagramInput(
                            panel = panelOf(content),
                            data = dataOf(frame),
                            zone = ZoneOffset.UTC,
                            files = SampleFiles(),
                        ),
                    )
                }
            }
        }
        compose.awaitCalculation()
    }
}
