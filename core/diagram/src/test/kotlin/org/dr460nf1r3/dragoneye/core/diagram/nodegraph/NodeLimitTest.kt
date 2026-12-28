package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from public/app/plugins/panel/nodeGraph/NodeGraph.test.tsx of Grafana 13.4.0 (AGPL-3.0-only), without the
 * markers that a click expands.
 */
class NodeLimitTest {
    private val graph =
        graph(5, "0" to "1", "0" to "2", "2" to "3", "3" to "4")

    @Test
    fun `the nodes next to a root come first`() {
        val limited = graph.limitedTo(2, isGrid = false)

        assertEquals(listOf("0", "1"), limited.nodes.map { it.id })
        assertEquals(listOf("0--1"), limited.edges.map { it.id })
    }

    @Test
    fun `the search goes from the roots into the breadth`() {
        val tree = graph(6, "5" to "3", "5" to "4", "3" to "0", "4" to "1", "0" to "2")

        assertEquals(listOf("5", "3", "4"), tree.limitedTo(3, isGrid = false).nodes.map { it.id })
    }

    @Test
    fun `a circle without a root starts at its first node`() {
        val circle = graph(4, "0" to "1", "1" to "2", "2" to "3", "3" to "0")

        assertEquals(listOf("0", "1", "3"), circle.limitedTo(3, isGrid = false).nodes.map { it.id })
    }

    @Test
    fun `a grid has the first nodes and no edges`() {
        val limited = graph.limitedTo(3, isGrid = true)

        assertEquals(listOf("0", "1", "2"), limited.nodes.map { it.id })
        assertEquals(emptyList<Graph.Edge>(), limited.edges)
    }

    @Test
    fun `a small graph stays as it is`() {
        assertEquals(graph, graph.limitedTo(5, isGrid = false))
    }

    private fun graph(
        count: Int,
        vararg ends: Pair<String, String>,
    ) = Graph(
        nodes = List(count) { id -> Graph.Node("$id", "$id", incoming = ends.count { it.second == "$id" }) },
        edges = ends.map { (source, target) -> Graph.Edge("$source--$target", source, target) },
    )
}
