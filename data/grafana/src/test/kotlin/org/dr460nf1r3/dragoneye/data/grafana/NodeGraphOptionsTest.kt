package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent.Layout
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent.Units
import org.junit.Assert.assertEquals
import org.junit.Test

class NodeGraphOptionsTest {
    @Test
    fun `reads the layout, the units and the colours of the arcs`() {
        val options =
            """
            {"layoutAlgorithm": "grid", "zoomMode": "greedy",
              "nodes": {"mainStatUnit": "r/min", "secondaryStatUnit": "ms/r",
                "arcs": [{"field": "arc__ok", "color": "green"}, {"field": "arc__none"}, {"color": "red"}]},
              "edges": {"mainStatUnit": "r/sec", "secondaryStatUnit": ""}}
            """.trimIndent()

        assertEquals(
            NodeGraphContent(
                layout = Layout.GRID,
                nodes = Units(main = "r/min", secondary = "ms/r"),
                edges = Units("r/sec"),
                arcColors = mapOf("arc__ok" to "green"),
            ),
            contentOf(type = "nodeGraph", options = options),
        )
    }

    @Test
    fun `a graph without options has the layers of Grafana`() {
        assertEquals(NodeGraphContent(Layout.LAYERED), contentOf(type = "nodeGraph", options = "{}"))
        assertEquals(
            NodeGraphContent(Layout.FORCE),
            contentOf(type = "nodeGraph", options = """{"layoutAlgorithm": "force"}"""),
        )
    }
}
