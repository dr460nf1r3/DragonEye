package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent.Units
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.GraphProblem.MissingField
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.GraphProblem.MissingNodes
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.GraphProblem.MissingNodes.Example
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val TRIANGLE = arrayOf("0" to "1", "0" to "2", "1" to "2")

/**
 * Ported from public/app/plugins/panel/nodeGraph/utils.test.ts, dataErrors.test.ts and Legend.test.tsx of
 * Grafana 13.4.0 (AGPL-3.0-only). The cases about the React objects are left out.
 */
class GraphDataTest {
    @Test
    fun `no frame gives an empty graph`() {
        assertEquals(Graph(), resultOf())
        assertEquals(Graph(), resultOf(Frame("other", null, listOf(fieldOf("value", 1.0)))))
    }

    @Test
    fun `the frames give nodes and edges`() {
        val graph = graphOf(nodesFrame(3), edgesFrame(*TRIANGLE))

        assertEquals(listOf("service:0", "service:1", "service:2"), graph.nodes.map { it.title })
        assertEquals(listOf(0, 1, 2), graph.nodes.map { it.incoming })
        val node = graph.nodes.first()
        assertEquals(
            listOf("service", "0.10", "2.00", "database"),
            node.run { listOf(subtitle, main, secondary, icon) },
        )
        assertEquals(listOf(0.5f, 0.5f), node.arcs.map { it.share })
        assertEquals(listOf("green", "red").map(MarkColor::named), node.arcs.map { it.color })
        assertEquals(40f, node.radius)
        assertEquals(listOf("0--1", "0--2", "1--2"), graph.edges.map { it.id })
        assertEquals(listOf("success", "errors"), graph.legend.map { it.name })
    }

    @Test
    fun `edges alone give their nodes with the sum of the incoming values`() {
        val graph = graphOf(edgesFrame(*TRIANGLE, stat = 1.0))

        assertEquals(listOf("0", "1", "2"), graph.nodes.map { it.title })
        assertEquals(listOf("", "1.00", "2.00"), graph.nodes.map { it.main })
        assertEquals(listOf("", "1.00", "2.00"), graph.nodes.map { it.secondary })
        assertEquals(listOf("1.00", "1.00", "1.00"), graph.edges.map { it.main })
    }

    @Test
    fun `an edge without its node refuses the whole graph`() {
        fun problem(vararg ends: Pair<String, String>) = resultOf(nodesFrame(1), edgesFrame(*ends))

        assertEquals(MissingNodes(1, listOf(Example("x--0", listOf("x")))), problem("x" to "0"))
        assertEquals(MissingNodes(1, listOf(Example("0--y", listOf("y")))), problem("0" to "y"))
        assertEquals(MissingNodes(1, listOf(Example("x--y", listOf("x", "y")))), problem("0" to "0", "x" to "y"))
        assertEquals(1, (resultOf(nodesFrame(0), edgesFrame("from" to "to")) as MissingNodes).edges)
    }

    @Test
    fun `all bad edges count, and the first five are examples`() {
        val ends = Array(7) { "missing" to "0" }

        val problem = resultOf(nodesFrame(1), edgesFrame(*ends)) as MissingNodes

        assertEquals(7, problem.edges)
        assertEquals(List(5) { Example("missing--0", listOf("missing")) }, problem.examples)
    }

    @Test
    fun `a missing field has its name`() {
        val edges = edgesFrame("0" to "0")

        fun without(field: String) = edges.copy(fields = edges.fields.filterNot { it.name == field })

        assertEquals(
            MissingField(frame = "nodes", field = "id"),
            resultOf(Frame(refId = "A", name = "nodes", fields = emptyList()), without("id")),
        )
        listOf("id", "source", "target").forEach { field ->
            assertEquals(MissingField("edges", field), resultOf(nodesFrame(1), without(field)))
        }
        assertEquals(MissingField(frame = "edges", field = "target"), resultOf(without("target")))
    }

    @Test
    fun `a frame counts by its name, its query or its fields`() {
        val nodes = nodesFrame(2)

        assertEquals(2, graphOf(nodes.copy(name = null, refId = "nodes")).nodes.size)
        assertEquals(2, graphOf(nodes.copy(name = null)).nodes.size)
        assertEquals(2, graphOf(edgesFrame("a" to "b").copy(name = null)).nodes.size)
        assertEquals(
            MissingField(frame = "nodes", field = "id"),
            resultOf(Frame("nodes", null, listOf(fieldOf("x", 1.0)))),
        )
    }

    @Test
    fun `the names of the fields can have large letters`() {
        val nodes =
            Frame(
                refId = "nodes",
                name = null,
                fields =
                    listOf(
                        fieldOf("ID", listOf("a")),
                        fieldOf("Title", listOf("Shop")),
                        fieldOf("SUBTITLE", listOf("service")),
                        fieldOf("mainStat", listOf("main")),
                        fieldOf("secondaryStat", listOf("second")),
                    ),
            )

        val node = graphOf(nodes).nodes.single()

        assertEquals(listOf("Shop", "service", "main", "second"), node.run { listOf(title, subtitle, main, secondary) })
    }

    @Test
    fun `the options of the panel give units and colours`() {
        val content =
            NodeGraphContent(
                nodes = Units(main = "r/min", secondary = "ms/r"),
                edges = Units(main = "r/sec", secondary = "ft^2"),
                arcColors = mapOf("ARC__success" to "blue"),
            )

        val graph =
            resultOf(nodesFrame(1), edgesFrame("0" to "0", stat = 3.0), content = content) as Graph

        assertEquals(listOf("0.10 r/min", "2.00 ms/r"), graph.nodes.single().run { listOf(main, secondary) })
        assertEquals(listOf("3.00 r/sec", "3.00 ft^2"), graph.edges.single().run { listOf(main, secondary) })
        assertEquals(listOf("blue", "red").map(MarkColor::named), graph.legend.map { it.color })
    }

    @Test
    fun `the first number is the value of a node without one`() {
        val nodes = Frame("nodes", null, listOf(fieldOf("id", listOf("a")), fieldOf("load", 7.0)))

        assertEquals("7.00", graphOf(nodes).nodes.single().main)
    }

    @Test
    fun `the data can have the places`() {
        val places = Column.Numbers(listOf(1.0, 2.0, 3.0))

        val graph = graphOf(nodesFrame(3, fieldOf("fixedX", places), fieldOf("fixedY", places)))

        assertTrue(graph.isFixed)
        assertEquals(Offset(1f, 1f), graph.nodes.first().place)
    }

    @Test
    fun `only some places are a mistake`() {
        val some = fieldOf("fixedX", null, 2.0, 3.0)

        assertEquals(GraphProblem.MixedPlaces, resultOf(nodesFrame(3, some)))
        assertEquals(GraphProblem.MixedPlaces, resultOf(nodesFrame(3, some, fieldOf("fixedY", 1.0, 2.0, 3.0))))
    }

    @Test
    fun `an edge has its line`() {
        val edges = edgesFrame("0" to "1", "1" to "0")
        val line =
            listOf(
                fieldOf("thickness", 4.0, null),
                fieldOf("color", listOf("red", null)),
                fieldOf("strokeDasharray", listOf("5 3", "x")),
                fieldOf("highlighted", Column.Booleans(listOf(true, false))),
            )

        val (first, second) = graphOf(nodesFrame(2), edges.copy(fields = edges.fields + line)).edges

        assertEquals(4f, first.thickness)
        assertEquals(MarkColor.named("red"), first.color)
        assertEquals(listOf(5f, 3f), first.dashes)
        assertTrue(first.isHighlighted)
        assertEquals(Graph.Edge(id = "1--0", source = "1", target = "0"), second.copy(facts = emptyList()))
    }

    @Test
    fun `arcs never go further than the full circle`() {
        val more = listOf(fieldOf("arc__a", 0.75, 1.5), fieldOf("arc__b", 0.75, 0.5), fieldOf("arc__c", 0.5, 0.0))
        val nodes =
            graphOf(Frame(refId = "A", name = "nodes", fields = listOf(fieldOf("id", listOf("0", "1"))) + more)).nodes

        assertEquals(listOf(listOf(0.75f, 0.25f), listOf(1f)), nodes.map { node -> node.arcs.map { it.share } })
    }

    @Test
    fun `a line with an odd number of lengths repeats them, and one with a mistake is full`() {
        val dashes = fieldOf("strokedasharray", listOf("4", "1 2 3", "4 x", "0 0"))
        val edges = edgesFrame("0" to "1", "0" to "1", "0" to "1", "0" to "1")

        assertEquals(
            listOf(listOf(4f, 4f), listOf(1f, 2f, 3f, 1f, 2f, 3f), emptyList(), emptyList()),
            graphOf(edges.copy(fields = edges.fields + dashes)).edges.map { it.dashes },
        )
    }

    @Test
    fun `the facts have the values and the details`() {
        val facts = graphOf(nodesFrame(1, fieldOf("detail__zone", listOf("eu-1")))).nodes.single().facts

        assertEquals(
            listOf(
                "mainstat" to "0.10",
                "secondarystat" to "2.00",
                "success" to "0.500",
                "errors" to "0.500",
                "zone" to "eu-1",
            ),
            facts.map(PlaneFact::name).zip(facts.map(PlaneFact::value)),
        )
    }

    @Test
    fun `a value has two decimals and its unit`() {
        assertEquals("2.35 ms", statText(2.345678, "ms", null))
        assertEquals("2.3", statText(2.345678, null, 1))
        assertEquals("Grafana reads 0 as not set", "2.35", statText(2.345678, "", 0))
        assertEquals("", statText(Double.NaN, "ms", null))
    }

    @Test
    fun `a node is connected to its neighbours`() {
        val graph = graphOf(nodesFrame(4), edgesFrame(*TRIANGLE))

        assertEquals(setOf("0", "1", "2"), graph.connected()["0"])
        assertEquals(setOf("3"), graph.connected()["3"])
    }

    @Test
    fun `the decimals of a value have a limit`() {
        assertEquals("2.5" + "0".repeat(99), statText(2.5, null, 2_000_000_000))
    }

    /** The texts of all nodes would need more memory than the app has. */
    @Test
    fun `makes only the nodes and the edges that the panel draws`() {
        val ends = Array(5_000) { "0" to "${it + 1}" }
        val graph = graphOf(nodesFrame(5_001), edgesFrame(*ends))
        val fromEdges = graphOf(edgesFrame(*ends))

        listOf(graph, fromEdges).forEach { shown ->
            assertEquals(listOf(200, 199), listOf(shown.nodes.size, shown.edges.size))
            assertEquals(listOf(5_001, 199), listOf(shown.allNodes, shown.allEdges))
        }
    }

    private fun graphOf(vararg frames: Frame) = resultOf(*frames) as Graph
}
