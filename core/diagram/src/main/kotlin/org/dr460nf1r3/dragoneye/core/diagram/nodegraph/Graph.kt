package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkName
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneFact

/** The radius of a node that does not have one of its own. */
internal const val NODE_RADIUS = 40f

@Immutable
internal data class Graph(
    val nodes: List<Node> = emptyList(),
    val edges: List<Edge> = emptyList(),
    val legend: List<MarkName> = emptyList(),
    /** Whether the data has the place of each node. */
    val isFixed: Boolean = false,
    /** The number of nodes in the data, which can be more than the panel draws. */
    val allNodes: Int = nodes.size,
    /** The number of edges between the nodes that the panel draws. */
    val allEdges: Int = edges.size,
) : GraphResult {
    /** The place of a node in the list says nothing about the picture. An edge refers to it by its [id]. */
    @Immutable
    data class Node(
        val id: String,
        val title: String,
        val subtitle: String = "",
        val main: String = "",
        val secondary: String = "",
        val arcs: List<Arc> = emptyList(),
        val color: MarkColor? = null,
        val icon: String = "",
        val radius: Float = NODE_RADIUS,
        val isHighlighted: Boolean = false,
        val place: Offset? = null,
        val facts: List<PlaneFact> = emptyList(),
        /** How many edges end here. A node without one is a root. */
        val incoming: Int = 0,
    )

    @Immutable
    data class Arc(
        val color: MarkColor,
        val share: Float,
    )

    @Immutable
    data class Edge(
        val id: String,
        val source: String,
        val target: String,
        val main: String = "",
        val secondary: String = "",
        val isHighlighted: Boolean = false,
        val thickness: Float = 1f,
        val color: MarkColor? = null,
        val dashes: List<Float> = emptyList(),
        val facts: List<PlaneFact> = emptyList(),
    )
}
