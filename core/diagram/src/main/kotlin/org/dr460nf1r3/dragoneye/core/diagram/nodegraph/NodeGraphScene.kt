package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import android.content.res.Resources
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.card.uniqueIds
import org.dr460nf1r3.dragoneye.core.diagram.icon.SvgIcon
import org.dr460nf1r3.dragoneye.core.diagram.icon.iconPath
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramScene
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneScales
import org.dr460nf1r3.dragoneye.core.diagram.plane.curveOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.onPlane
import org.dr460nf1r3.dragoneye.core.diagram.plane.unionOf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val LOOP_POINTS = 16
private const val MARGIN = 5f

/** Like Grafana, it dims the nodes and the edges that have nothing to do with the selected one. */
@Stable
internal class NodeGraphScene(
    graph: Graph,
    layout: GraphLayout,
    icons: Map<String, SvgIcon>,
    words: Resources,
) : DiagramScene {
    override val nameSize: Float get() = NODE_NAME
    private val nodes =
        graph.nodes.mapIndexed { index, node ->
            DrawnNode(node, layout.places[index], icons[iconPath(node.icon)])
        }
    private val edges = drawnEdges(graph.edges, nodes, layout)
    private val nodeLooks = nodes.map(::NodeLook)
    private val edgeLooks = edges.mapNotNull(EdgeLook::lookOf)

    // What stays bright next to a selected node or a selected edge.
    private val near: Map<String, Set<String>> =
        run {
            val connected = graph.connected()
            val byNode = nodes.associate { it.node.id to it.id }
            nodes.associate { drawn ->
                drawn.id to connected.getValue(drawn.node.id).mapTo(mutableSetOf(), byNode::getValue)
            } + edges.associate { it.id to setOf(it.id, it.source.id, it.target.id) }
        }
    private val nodeItems =
        nodes.map { drawn ->
            PlaneItem(
                id = drawn.id,
                title = drawn.name,
                facts = drawn.node.facts,
                area = PlaneArea.Disc(drawn.center, drawn.node.radius),
                note = drawn.node.subtitle,
            )
        }
    private val edgeItems =
        edges.map { drawn ->
            PlaneItem(
                id = drawn.id,
                title = words.getString(R.string.diagram_edge, drawn.source.name, drawn.target.name),
                facts = drawn.edge.facts,
                area = PlaneArea.Line(drawn.line.ifEmpty { listOf(drawn.source.center, drawn.target.center) }),
            )
        }

    override val items = edgeItems + nodeItems
    override val byId = items.associateBy(PlaneItem::id)
    override val listed = nodeItems + edgeItems
    override val scales = PlaneScales(largestFit = 1f, largest = 4f)
    override val bounds =
        unionOf(nodes.map { it.space } + edges.map { it.space }).inflate(MARGIN)

    override fun DrawScope.draw(
        place: PlanePlace,
        selected: String?,
        pen: PlanePen,
    ) {
        onPlane(place) {
            val visible = place.visible
            edgeLooks.forEach { look ->
                val emphasis = look.drawn.emphasis(selected)
                if (look.drawn.space.overlaps(visible)) {
                    drawEdge(look = look, emphasis = emphasis, place = place, pen = pen)
                }
            }
            nodeLooks.forEach { look ->
                val emphasis = look.drawn.emphasis(selected)
                if (look.drawn.space.overlaps(visible)) {
                    drawNode(look = look, emphasis = emphasis, place = place, pen = pen)
                }
            }
        }
    }

    // Everything is near if nothing is selected.
    private fun DrawnNode.emphasis(selected: String?) =
        when {
            id == selected -> Emphasis.SELECTED
            near[selected]?.contains(id) != false -> Emphasis.NEAR
            else -> Emphasis.FAR
        }

    private fun DrawnEdge.emphasis(selected: String?) =
        when {
            id == selected -> Emphasis.SELECTED
            selected !in near || source.id == selected || target.id == selected -> Emphasis.NEAR
            else -> Emphasis.FAR
        }
}

internal fun drawnEdges(
    edges: List<Graph.Edge>,
    nodes: List<DrawnNode>,
    layout: GraphLayout,
): List<DrawnEdge> {
    val byId = nodes.associateBy { it.node.id }
    val ids = uniqueIds(edges.map { it.id.ifEmpty { "${it.source} ${it.target}" } })
    return edges.mapIndexed { index, edge ->
        val source = byId.getValue(edge.source)
        val target = byId.getValue(edge.target)
        val way =
            if (source == target) {
                source.loop()
            } else {
                curveOf(listOf(source.center) + layout.bends[index].orEmpty() + target.center)
            }
        DrawnEdge(id = "edge:${ids[index]}", edge = edge, source = source, target = target, way = way)
    }
}

// An edge from a node to itself has no length, so it goes around the upper right side of the node.
private fun DrawnNode.loop(): List<Offset> {
    val radius = node.radius
    val middle = center + Offset(x = radius, y = -radius)
    return List(LOOP_POINTS + 1) { index ->
        val angle = 2 * PI * index / LOOP_POINTS + 3 * PI / 4
        middle + Offset(x = cos(angle).toFloat(), y = sin(angle).toFloat()) * radius
    }
}
