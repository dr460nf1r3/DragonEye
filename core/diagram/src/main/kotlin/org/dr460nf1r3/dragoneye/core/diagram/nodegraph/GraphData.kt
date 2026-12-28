package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.diagram.dimension.numberAt
import org.dr460nf1r3.dragoneye.core.diagram.dimension.plainAt
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.GraphProblem.MissingField
import org.dr460nf1r3.dragoneye.core.diagram.nodegraph.GraphProblem.MissingNodes

private const val NODES = "nodes"
private const val EDGES = "edges"
internal const val ID = "id"
internal const val SOURCE = "source"
internal const val TARGET = "target"
private const val ARC = "arc__"
private const val MOST_EXAMPLES = 5
private val EDGE_FIELDS = listOf(ID, SOURCE, TARGET)

/** Ported from public/app/plugins/panel/nodeGraph/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun graphOf(
    shown: List<ShownFrame>,
    content: NodeGraphContent,
): GraphResult {
    val (nodes, edges) = shown.graphFrames().toList().map { frame -> frame?.let(::GraphFields) }
    return when {
        nodes != null -> graphOfNodes(nodes, edges, content)
        edges != null -> missingFieldOf(edges) ?: graphOfEdges(edges, content.edges)
        else -> Graph()
    }
}

/** The first frame with nodes and the first one with edges. */
internal fun List<ShownFrame>.graphFrames(): Pair<ShownFrame?, ShownFrame?> {
    val kinds = asReversed().associateBy { GraphFields(it).kind }
    return kinds[NODES] to kinds[EDGES]
}

/** Each node with all nodes that an edge connects to it. */
internal fun Graph.connected(): Map<String, Set<String>> {
    val connected = nodes.associate { it.id to mutableSetOf(it.id) }
    edges.forEach { edge ->
        connected.getValue(edge.source) += edge.target
        connected.getValue(edge.target) += edge.source
    }
    return connected
}

private val GraphFields.kind: String?
    get() {
        val names = listOfNotNull(frame.name, frame.refId).map { it.lowercase() }
        return when {
            EDGES in names -> EDGES
            NODES in names -> NODES
            named(SOURCE) != null -> EDGES
            named(ID) != null -> NODES
            else -> null
        }
    }

private fun missingFieldOf(edges: GraphFields) =
    EDGE_FIELDS.firstOrNull { edges.named(it) == null }?.let { MissingField(frame = EDGES, field = it) }

private fun graphOfNodes(
    frame: GraphFields,
    edges: GraphFields?,
    content: NodeGraphContent,
): GraphResult {
    if (frame.named(ID) == null) return MissingField(frame = NODES, field = ID)
    val places = listOf("fixedx", "fixedy").map { frame.named(it) }
    val filled = places.sumOf { place -> (0 until frame.size).count { place.numberAt(it) != null } }
    val isFixed = filled > 0 && filled == places.size * frame.size
    val arcs = frame.withPrefix(ARC).map { ArcField(it, content.arcColors) }
    val nodes = List(frame.size) { row -> frame.nodeAt(row, arcs, content.nodes) }.associateBy { it.id }
    return when {
        filled > 0 && !isFixed -> {
            GraphProblem.MixedPlaces
        }

        edges == null -> {
            Graph(nodes.values.toList(), legend = arcs.map(ArcField::name), isFixed = isFixed)
        }

        else -> {
            missingFieldOf(edges)
                ?: missingNodesOf(edges, nodes.keys)
                ?: Graph(
                    nodes = nodes.values.withIncoming(edges),
                    edges = edges.edges(content.edges),
                    legend = arcs.map(ArcField::name),
                    isFixed = isFixed,
                )
        }
    }
}

private fun Collection<Graph.Node>.withIncoming(edges: GraphFields): List<Graph.Node> {
    val counts = (0 until edges.size).groupingBy { edges.named(TARGET).plainAt(it) }.eachCount()
    return map { it.copy(incoming = counts[it.id] ?: 0) }
}

private fun missingNodesOf(
    edges: GraphFields,
    nodes: Set<String>,
): MissingNodes? {
    val bad =
        (0 until edges.size).mapNotNull { row ->
            val missing = listOf(SOURCE, TARGET).map { edges.named(it).plainAt(row) }.filterNot(nodes::contains)
            if (missing.isEmpty()) null else MissingNodes.Example(edges.named(ID).plainAt(row), missing)
        }
    return if (bad.isEmpty()) null else MissingNodes(bad.size, bad.take(MOST_EXAMPLES))
}

// The value of a node is the sum of the values of the edges that end there.
private fun graphOfEdges(
    frame: GraphFields,
    units: NodeGraphContent.Units,
): Graph {
    val edges = frame.edges(units)
    val incoming = edges.indices.groupBy { edges[it].target }

    val ids = edges.flatMapTo(linkedSetOf()) { listOf(it.source, it.target) }
    val nodes =
        ids.map { id ->
            val rows = incoming[id].orEmpty()
            val values = frame.main.sumOf(rows, units.main) to frame.secondary.sumOf(rows, units.secondary)
            Graph.Node(
                id = id,
                title = id,
                main = values.first,
                secondary = values.second,
                facts = frame.factsAt(row = -1, texts = values),
                incoming = rows.size,
            )
        }
    return Graph(nodes, edges)
}

private fun ShownField?.sumOf(
    rows: List<Int>,
    unit: String?,
): String {
    val isSummable = rows.isNotEmpty() && this != null && field.column is Column.Numbers
    return if (isSummable) statOf(rows.sumOf { numberAt(it) ?: 0.0 }, unit) else ""
}
