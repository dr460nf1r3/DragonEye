package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from public/app/plugins/panel/nodeGraph/NodeGraph.test.tsx of Grafana 13.4.0 (AGPL-3.0-only), without the
 * markers that a click expands.
 */
class NodeLimitTest {
    private val graph = shape(5, "0" to "1", "0" to "2", "2" to "3", "3" to "4")

    @Test
    fun `the nodes next to a root come first`() {
        val nodes = graph.nodes(limit = 2)

        assertEquals(listOf("0", "1"), nodes.toList())
        assertEquals(listOf(0), graph.edgesBetween(nodes))
    }

    @Test
    fun `the search goes from the roots into the breadth`() {
        val tree = shape(6, "5" to "3", "5" to "4", "3" to "0", "4" to "1", "0" to "2")

        assertEquals(listOf("5", "3", "4"), tree.nodes(limit = 3).toList())
    }

    @Test
    fun `a circle without a root starts at its first node`() {
        val circle = shape(4, "0" to "1", "1" to "2", "2" to "3", "3" to "0")

        assertEquals(listOf("0", "1", "3"), circle.nodes(limit = 3).toList())
    }

    @Test
    fun `a grid has the first nodes and no edges`() {
        val grid = shape(5, "0" to "1", "1" to "2", isGrid = true)

        assertEquals(listOf("0", "1", "2"), grid.nodes(limit = 3).toList())
        assertEquals(emptyList<Int>(), grid.edgesBetween(listOf("0", "1", "2")))
    }

    @Test
    fun `a small graph stays as it is`() {
        assertEquals(List(5) { "$it" }, graph.nodes(limit = 5).toList())
    }

    private fun shape(
        count: Int,
        vararg ends: Pair<String, String>,
        isGrid: Boolean = false,
    ) = GraphShape(ids = List(count) { "$it" }, ends = ends.toList(), isGrid = isGrid)
}
