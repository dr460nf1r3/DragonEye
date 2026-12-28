package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import org.dr460nf1r3.dragoneye.core.chart.mark.ShownField
import org.dr460nf1r3.dragoneye.core.chart.mark.ShownFrame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.NodeGraphContent.Layout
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
        edges != null -> missingFieldOf(edges) ?: graphOfEdges(edges, content)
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

// As in Grafana, the last one of several nodes with the same name counts.
private fun graphOfNodes(
    frame: GraphFields,
    edges: GraphFields?,
    content: NodeGraphContent,
): GraphResult {
    val places = listOf("fixedx", "fixedy").map { frame.named(it) }
    val filled = places.sumOf { place -> (0 until frame.size).count { place.numberAt(it) != null } }
    val isFixed = filled > 0 && filled == places.size * frame.size
    val arcs = frame.withPrefix(ARC).map { ArcField(it, content.arcColors) }
    val rowOf = (0 until frame.size).associateBy { frame.named(ID).plainAt(it) }
    val problem =
        when {
            frame.named(ID) == null -> MissingField(frame = NODES, field = ID)
            filled > 0 && !isFixed -> GraphProblem.MixedPlaces
            edges == null -> null
            else -> missingFieldOf(edges) ?: missingNodesOf(edges, rowOf.keys)
        }
    if (problem != null) return problem

    val ends = edges?.ends().orEmpty()
    val shape = GraphShape(rowOf.keys, ends, isGrid = content.layout == Layout.GRID)
    val shown = shape.nodes()
    val rows = shape.edgesBetween(shown)
    val incoming = ends.groupingBy { it.second }.eachCount()
    return Graph(
        nodes =
            shown.map { id ->
                frame.nodeAt(rowOf.getValue(id), arcs, content.nodes).copy(incoming = incoming[id] ?: 0)
            },
        edges = edges?.edges(rows.drawnEdges(), content.edges).orEmpty(),
        legend = arcs.map(ArcField::name),
        isFixed = isFixed,
        allNodes = rowOf.size,
        allEdges = rows.size,
    )
}

private fun GraphFields.ends(): List<Pair<String, String>> {
    val (sources, targets) = listOf(SOURCE, TARGET).map(::named)
    return List(size) { sources.plainAt(it) to targets.plainAt(it) }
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
    content: NodeGraphContent,
): Graph {
    val units = content.edges
    val ends = frame.ends()
    val incoming = ends.indices.groupBy { ends[it].second }
    val ids = ends.flatMapTo(linkedSetOf()) { (source, target) -> listOf(source, target) }
    val shape = GraphShape(ids, ends, isGrid = content.layout == Layout.GRID)
    val shown = shape.nodes()
    val rows = shape.edgesBetween(shown)
    val nodes =
        shown.map { id ->
            val own = incoming[id].orEmpty()
            val values = frame.main.sumOf(own, units.main) to frame.secondary.sumOf(own, units.secondary)
            Graph.Node(
                id = id,
                title = id,
                main = values.first,
                secondary = values.second,
                facts = frame.factsAt(row = -1, texts = values),
                incoming = own.size,
            )
        }
    return Graph(
        nodes = nodes,
        edges = frame.edges(rows.drawnEdges(), units),
        allNodes = ids.size,
        allEdges = rows.size,
    )
}

private fun ShownField?.sumOf(
    rows: List<Int>,
    unit: String?,
): String {
    val isSummable = rows.isNotEmpty() && this != null && field.column is Column.Numbers
    return if (isSummable) statOf(rows.sumOf { numberAt(it) ?: 0.0 }, unit) else ""
}
