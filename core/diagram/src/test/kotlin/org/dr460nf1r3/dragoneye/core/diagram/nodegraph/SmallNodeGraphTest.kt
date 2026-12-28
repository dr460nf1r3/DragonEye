package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.DiagramInput
import org.dr460nf1r3.dragoneye.core.diagram.PanelDiagram
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SmallNodeGraphTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a card whose names are too small says where they are`() {
        show(nodes = 12)

        compose.onNodeWithText("Open the panel to read the names.").assertIsDisplayed()
    }

    @Test
    fun `a card with names needs no hint`() {
        show(nodes = 2)

        compose.onNodeWithText("Open the panel to read the names.").assertDoesNotExist()
    }

    private fun show(nodes: Int) {
        val edges = edgesFrame(*Array(nodes - 1) { "$it" to "${it + 1}" })
        val data = dataOf(nodesFrame(nodes), edges)
        compose.setContent {
            Themed {
                Box(Modifier.size(width = 360.dp, height = 220.dp)) {
                    PanelDiagram(
                        DiagramInput(
                            panel = panelOf(NodeGraphContent()),
                            data = data,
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
