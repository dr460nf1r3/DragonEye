package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import android.content.res.Resources
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.icon.SvgIcon
import org.dr460nf1r3.dragoneye.core.diagram.icon.iconPath
import org.dr460nf1r3.dragoneye.core.diagram.plane.DiagramScene
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneArea
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneItem
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePen
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlanePlace
import org.dr460nf1r3.dragoneye.core.diagram.plane.PlaneScales
import org.dr460nf1r3.dragoneye.core.diagram.plane.curveOf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val LOOP_POINTS = 16
private const val MARGIN = 5f
private const val FAR = 0.35f

/** Like Grafana, it dims the nodes and the edges that have nothing to do with the selected one. */
@Stable
internal class NodeGraphScene(
    graph: Graph,
    layout: GraphLayout,
    icons: Map<String, SvgIcon>,
    words: Resources,
) : DiagramScene {
    private val nodes =
        graph.nodes.mapIndexed { index, node ->
            DrawnNode(node, layout.places[index], icons[iconPath(node.icon)])
        }
    private val edges = drawnEdges(graph.edges, nodes, layout)
    private val neighbours by lazy { nodes.associate { it.id to graph.connectedTo(it.node.id) } }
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
                area = PlaneArea.Line(drawn.line),
            )
        }

    override val items = edgeItems + nodeItems
    override val listed = nodeItems + edgeItems
    override val scales = PlaneScales(largestFit = 1f, largest = 4f)
    override val bounds =
        (nodes.map { it.space } + edges.map { it.space }).reduce { all, space -> all.around(space) }.inflate(MARGIN)

    override fun DrawScope.draw(
        place: PlanePlace,
        selected: String?,
        pen: PlanePen,
    ) {
        val edge = edges.find { it.id == selected }
        val near = if (edge == null) neighbours[selected] else setOf(edge.source.node.id, edge.target.node.id)
        val chosen = nodes.find { it.id == selected }?.run { node.id }
        edges.filter { it.space.overlaps(place.visible) }.forEach { drawn ->
            val isNear = near == null || drawn == edge || chosen?.let(drawn::touches) == true
            drawEdge(
                drawn = drawn,
                place = place,
                pen = pen,
                isSelected = drawn == edge,
                alpha = if (isNear) 1f else FAR,
            )
        }
        nodes.filter { it.space.overlaps(place.visible) }.forEach { drawn ->
            val isNear = near == null || drawn.node.id in near
            drawNode(
                drawn = drawn,
                place = place,
                pen = pen,
                isSelected = drawn.id == selected,
                alpha = if (isNear) 1f else FAR,
            )
        }
    }
}

internal fun drawnEdges(
    edges: List<Graph.Edge>,
    nodes: List<DrawnNode>,
    layout: GraphLayout,
): List<DrawnEdge> {
    val byId = nodes.associateBy { it.node.id }
    return edges.mapIndexed { index, edge ->
        val source = byId.getValue(edge.source)
        val target = byId.getValue(edge.target)
        val way =
            if (source == target) {
                source.loop()
            } else {
                curveOf(listOf(source.center) + layout.bends[index].orEmpty() + target.center)
            }
        DrawnEdge(id = "edge:$index", edge = edge, source = source, target = target, way = way)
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

internal fun Rect.around(other: Rect) =
    Rect(
        left = minOf(a = left, b = other.left),
        top = minOf(a = top, b = other.top),
        right = maxOf(a = right, b = other.right),
        bottom = maxOf(a = bottom, b = other.bottom),
    )
