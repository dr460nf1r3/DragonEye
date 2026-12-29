package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.ui.unit.DpSize
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent.Layout
import org.dr460nf1r3.dragoneye.core.diagram.Diagram
import org.dr460nf1r3.dragoneye.core.diagram.DiagramRequest
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.diagram.icon.iconPath
import org.dr460nf1r3.dragoneye.core.diagram.icon.icons
import org.dr460nf1r3.dragoneye.core.diagram.noData

// A name is below its node, so nodes need more space between them in the direction of the height.
private val GAPS_DOWN = NodeGaps(along = 170f, across = 150f)
private val GAPS_RIGHT = NodeGaps(along = 220f, across = 140f)

internal suspend fun nodeGraphDiagram(
    request: DiagramRequest,
    content: NodeGraphContent,
): Diagram =
    when (val result = graphOf(request.frames, content)) {
        is Graph -> if (result.nodes.isEmpty()) noData(request.words) else drawing(result, request, content)
        is GraphProblem -> Diagram.Message(result.text(request.words))
    }

private suspend fun drawing(
    graph: Graph,
    request: DiagramRequest,
    content: NodeGraphContent,
): Diagram {
    val words = request.words
    val isGrid = content.layout == Layout.GRID
    val icons =
        request.input.files
            .icons(graph.nodes.filter { it.icon.isNotEmpty() }.mapTo(mutableSetOf()) { iconPath(it.icon) })
    return Diagram.Drawing(
        scene =
            NodeGraphScene(
                graph = graph,
                layout = layoutOf(graph, isGrid, request.space),
                icons = icons,
                words = words,
            ),
        description =
            words.getString(
                R.string.diagram_graph,
                words.getQuantityString(R.plurals.diagram_nodes, graph.nodes.size, graph.nodes.size),
                words.getQuantityString(R.plurals.diagram_edges, graph.edges.size, graph.edges.size),
            ),
        legend = graph.legend,
        notices =
            listOfNotNull(
                words.limitOf(R.string.diagram_some_nodes, shown = graph.nodes.size, all = graph.allNodes),
                words.limitOf(R.string.diagram_some_edges, shown = graph.edges.size, all = graph.allEdges),
            ),
    )
}

private fun Resources.limitOf(
    @StringRes text: Int,
    shown: Int,
    all: Int,
): String? = if (shown < all) getString(text, shown, all) else null

private fun layoutOf(
    graph: Graph,
    isGrid: Boolean,
    space: DpSize,
): GraphLayout {
    val places = graph.nodes.mapNotNull { it.place }
    val isDownward = space.height > space.width
    val indices = graph.nodes.withIndex().associate { (index, node) -> node.id to index }
    return when {
        graph.isFixed -> {
            GraphLayout(places)
        }

        isGrid -> {
            gridLayout(graph.nodes.size, space.width.value)
        }

        else -> {
            layeredLayout(
                count = graph.nodes.size,
                links =
                    graph.edges.map {
                        Link(source = indices.getValue(it.source), target = indices.getValue(it.target))
                    },
                gaps = (if (isDownward) GAPS_DOWN else GAPS_RIGHT).around(graph.nodes.maxOf { it.radius }),
                isDownward = isDownward,
            )
        }
    }
}

private fun NodeGaps.around(radius: Float): NodeGaps {
    val more = (2 * (radius - NODE_RADIUS)).coerceAtLeast(0f)
    return NodeGaps(along = along + more, across = across + more)
}

private fun GraphProblem.text(words: Resources): String =
    when (this) {
        is GraphProblem.MissingField -> {
            words.getString(R.string.diagram_missing_field, frame, field)
        }

        is GraphProblem.MissingNodes -> {
            val list =
                examples.joinToString {
                    words.getString(R.string.diagram_missing_node, it.edge, it.nodes.joinToString())
                }
            words.getQuantityString(R.plurals.diagram_missing_nodes, edges, edges, list)
        }

        GraphProblem.MixedPlaces -> {
            words.getString(R.string.diagram_mixed_places)
        }
    }
