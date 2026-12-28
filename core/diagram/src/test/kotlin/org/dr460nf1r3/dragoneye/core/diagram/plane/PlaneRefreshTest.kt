package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import org.dr460nf1r3.dragoneye.core.dashboard.model.CanvasContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.diagram.RefreshedPanel
import org.dr460nf1r3.dragoneye.core.diagram.canvas.metric
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.geomap.markers
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.edgesFrame
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.nodesFrame
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A selection belongs to an element and not to a place in the data. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PlaneRefreshTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a node that is no longer there loses its card with a notice`() {
        val panel = shown(NodeGraphContent(), nodesFrame(3))
        panel.open("service:2")

        panel.refresh(nodesFrame(2)) { panel.has(GONE) }

        compose.onNodeWithText("“service:2” $GONE").assertIsDisplayed()
        panel.open("service:1")
        assertFalse(panel.has(GONE))
    }

    @Test
    fun `an edge keeps its card if another one comes before it`() {
        val panel = shown(NodeGraphContent(), nodesFrame(3), edgesFrame("0" to "1", stat = 5.0))
        panel.open("From service:0 to service:1")

        panel.refresh(nodesFrame(3), edgesFrame("1" to "2", "0" to "1", stat = 7.0)) { panel.has("7") }

        compose.onNodeWithText("From service:0 to service:1").assertIsDisplayed()
    }

    @Test
    fun `a marker of a map keeps its card if another row comes before it`() {
        val panel = shown(GeomapContent(listOf(markers())), towns("Lima", "Berlin"))
        panel.open("Berlin")

        panel.refresh(towns("Rome", "Lima", "Berlin", load = 60)) { panel.has("60") }

        assertTrue(panel.has("Berlin"))

        panel.refresh(towns("Rome", "Lima")) { panel.has(GONE) }
        compose.onNodeWithText("“Berlin” $GONE").assertIsDisplayed()
    }

    @Test
    fun `an element of a canvas shows its new value`() {
        val panel = shown(CanvasContent(listOf(metric("Tank", field = "level"))), level(40))
        panel.open("Tank")

        panel.refresh(level(72)) { panel.has("72") }

        compose.onNodeWithText("Tank").assertIsDisplayed()
        assertFalse(panel.has("40"))
    }

    private fun shown(
        content: PanelContent,
        vararg frames: Frame,
    ) = RefreshedPanel(compose, content).apply { show(*frames) }

    private fun RefreshedPanel.open(name: String) {
        press("List")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(name))
        press(name)
    }

    private fun level(value: Int) = Frame(refId = "A", name = "", fields = listOf(fieldOf("level", value)))

    private fun towns(
        vararg names: String,
        load: Int = 40,
    ) = Frame(
        refId = "A",
        name = "",
        fields =
            listOf(
                fieldOf("city", names.asList()),
                fieldOf("latitude", *Array(names.size) { 10 * names[it].length }),
                fieldOf("longitude", *Array(names.size) { 5 * names[it].length }),
                fieldOf("load", *Array(names.size) { load }),
            ),
    )

    private companion object {
        const val GONE = "is no longer in the data."
    }
}
