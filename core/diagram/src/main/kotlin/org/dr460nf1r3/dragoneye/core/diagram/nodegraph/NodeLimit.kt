package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

private const val MOST_NODES = 200
private const val MOST_EDGES = 1_000

/** The [ids] of the nodes and the [ends] of the edges. The app only makes the texts of the elements that it draws. */
internal class GraphShape(
    private val ids: Collection<String>,
    private val ends: List<Pair<String, String>>,
    private val isGrid: Boolean,
) {
    /**
     * The nodes that the panel draws. If there are too many, these are the first ones on the way from the roots.
     * Ported from public/app/plugins/panel/nodeGraph/useNodeLimit.ts of Grafana 13.4.0 (AGPL-3.0-only), without
     * its markers.
     */
    fun nodes(limit: Int = MOST_NODES): Collection<String> =
        when {
            ids.size <= limit -> ids
            isGrid -> ids.take(limit)
            else -> reachable(limit)
        }

    /** The rows of the edges between the [nodes]. A grid has no edges. */
    fun edgesBetween(nodes: Collection<String>): List<Int> {
        val drawn = nodes.toSet()
        return if (isGrid) emptyList() else ends.indices.filter { ends[it].first in drawn && ends[it].second in drawn }
    }

    private fun reachable(limit: Int): Set<String> {
        val neighbours = mutableMapOf<String, MutableList<String>>()
        ends.forEach { (source, target) ->
            neighbours.getOrPut(source, ::mutableListOf) += target
            neighbours.getOrPut(target, ::mutableListOf) += source
        }
        val targets = ends.mapTo(mutableSetOf()) { it.second }
        val queue = ArrayDeque(ids.filter { it !in targets }.ifEmpty { ids.take(1) })
        val visible = linkedSetOf<String>()
        while (visible.size < limit && queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (visible.add(current)) queue += neighbours[current].orEmpty()
        }
        return visible
    }
}

/** The first of the edges, whose number grows with the square of the number of nodes. */
internal fun List<Int>.drawnEdges(): List<Int> = take(MOST_EDGES)
