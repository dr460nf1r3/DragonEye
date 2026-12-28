package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.diagram
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val TALL = DpSize(width = 400.dp, height = 700.dp)
private val WIDE = DpSize(width = 360.dp, height = 160.dp)

@RunWith(RobolectricTestRunner::class)
class NodeGraphDiagramTest {
    private val edges = edgesFrame("0" to "1", "0" to "2", stat = 3.0)

    @Test
    fun `the list has the nodes and then the edges`() {
        val (scene, description) = drawing(nodesFrame(3), edges)

        assertEquals("3 nodes, 2 edges", description)
        assertEquals(
            listOf("service:0", "service:1", "service:2", "From service:0 to service:1", "From service:0 to service:2"),
            scene.listed.map(PlaneItem::title),
        )
        assertEquals("service", scene.listed.first().note)
        assertEquals(
            listOf("3.00", "3.00"),
            scene.listed
                .last()
                .facts
                .map { it.value },
        )
        assertEquals("A node is above the edges", scene.listed.first(), scene.items[2])
    }

    @Test
    fun `the edges go down on a tall screen and to the right on a wide one`() {
        fun way(space: DpSize): Pair<Boolean, Boolean> {
            val (first, second) = drawing(nodesFrame(2), edgesFrame("0" to "1"), space = space).centers()
            return (first.x == second.x) to (first.y == second.y)
        }

        assertEquals(true to false, way(TALL))
        assertEquals(false to true, way(WIDE))
    }

    @Test
    fun `a grid has no edges`() {
        val drawing = drawing(nodesFrame(4), edges, content = NodeGraphContent(NodeGraphContent.Layout.GRID))

        assertEquals("4 nodes, 0 edges", drawing.description)
        assertEquals("The width has space for two columns", 2, drawing.centers().distinctBy { it.x }.size)
    }

    @Test
    fun `the places of the data stay`() {
        val places = arrayOf(fieldOf("fixedX", 10.0, 500.0), fieldOf("fixedY", 20.0, -300.0))

        val centers = drawing(nodesFrame(2, *places), edgesFrame("0" to "1")).centers()

        assertEquals(listOf(10f to 20f, 500f to -300f), centers.map { it.x to it.y })
    }

    @Test
    fun `an edge between two nodes without a gap goes from middle to middle`() {
        val places = arrayOf(fieldOf("fixedX", 0, 50), fieldOf("fixedY", 0, 0))

        val edge = drawing(nodesFrame(2, *places), edgesFrame("0" to "1")).scene.items.first()

        assertEquals(PlaneArea.Line(listOf(Offset.Zero, Offset(x = 50f, y = 0f))), edge.area)
        assertEquals(Offset(x = 25f, y = 0f), edge.area.middle)
    }

    @Test
    fun `a large graph shows 200 nodes and says it`() {
        val chain = Array(300) { "$it" to "${it + 1}" }

        val drawing = drawing(nodesFrame(301), edgesFrame(*chain))

        assertEquals("200 nodes, 199 edges", drawing.description)
        assertEquals(listOf("Nodes: only the first 200 of 301"), drawing.notices)
        assertEquals(emptyList<String>(), drawing(nodesFrame(200)).notices)
    }

    @Test
    fun `a graph with many edges shows 1,000 of them and says it`() {
        val all = Array(10_000) { "${it % 200}" to "${(it * 7 + it / 200) % 200}" }

        val drawing = drawing(nodesFrame(200), edgesFrame(*all))

        assertEquals("200 nodes, 1000 edges", drawing.description)
        assertEquals(listOf("Edges: only the first 1000 of 10000"), drawing.notices)
        val fewer = all.take(1_000).toTypedArray()
        assertEquals(emptyList<String>(), drawing(nodesFrame(200), edgesFrame(*fewer)).notices)
    }

    @Test
    fun `an edge to its own node can be touched`() {
        val scene = drawing(nodesFrame(1), edgesFrame("0" to "0")).scene
        val line = scene.items.first().area as PlaneArea.Line

        assertTrue(line.points.size > 2)
    }

    @Test
    fun `an edge starts below the name of its node`() {
        val drawing = drawing(nodesFrame(2), edgesFrame("0" to "1"))

        val line =
            drawing.scene.items
                .first()
                .area as PlaneArea.Line
        val name = drawing.centers().first().y + NODE_RADIUS + 30f
        assertTrue("$line $name", line.points.first().y >= name)
    }

    @Test
    fun `the names of the arcs are the legend`() {
        assertEquals(listOf("success", "errors"), drawing(nodesFrame(1)).legend.map { it.name })
    }

    @Test
    fun `the texts are inside of the bounds`() {
        val bounds = drawing(nodesFrame(1)).scene.bounds

        assertTrue("$bounds", bounds.width >= 140f && bounds.height >= 2 * NODE_RADIUS + 30f)
    }

    @Test
    fun `a problem of the data is a message`() {
        val edge = edgesFrame("0" to "x")
        assertEquals(
            Diagram.Message("1 edge leads to a node that is not in the data: 0--x (x)"),
            show(nodesFrame(1), edge),
        )
        assertEquals(
            Diagram.Message("The frame “edges” has no field “target”."),
            show(nodesFrame(1), edge.copy(fields = edge.fields.filterNot { it.name == "target" })),
        )
        assertEquals(
            Diagram.Message("Each node needs a number in fixedX and fixedY."),
            show(nodesFrame(1, fieldOf("fixedX", 1.0))),
        )
        assertEquals(Diagram.Message("No data"), show())
        assertEquals(Diagram.Message("No data"), show(nodesFrame(0)))
    }

    private fun show(
        vararg frames: Frame,
        space: DpSize = TALL,
        content: NodeGraphContent = NodeGraphContent(),
    ) = diagram(panelOf(content), dataOf(*frames), space)

    private fun drawing(
        vararg frames: Frame,
        space: DpSize = TALL,
        content: NodeGraphContent = NodeGraphContent(),
    ) = checkNotNull(show(*frames, space = space, content = content)) as Diagram.Drawing

    private fun Diagram.Drawing.centers() = scene.items.mapNotNull { (it.area as? PlaneArea.Disc)?.center }
}
