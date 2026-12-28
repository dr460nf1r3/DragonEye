package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

/**
 * The first nodes on the way from the roots, with the edges between them.
 * Ported from public/app/plugins/panel/nodeGraph/useNodeLimit.ts of Grafana 13.4.0 (AGPL-3.0-only), without
 * its markers.
 */
internal fun Graph.limitedTo(
    limit: Int,
    isGrid: Boolean,
): Graph =
    when {
        nodes.size <= limit -> this
        isGrid -> copy(nodes = nodes.take(limit), edges = emptyList())
        else -> withOnly(reachable(limit))
    }

private fun Graph.reachable(limit: Int): Set<String> {
    val neighbours = mutableMapOf<String, MutableList<String>>()
    edges.forEach { edge ->
        neighbours.getOrPut(edge.source, ::mutableListOf) += edge.target
        neighbours.getOrPut(edge.target, ::mutableListOf) += edge.source
    }
    val roots = nodes.filter { it.incoming == 0 }.ifEmpty { nodes.take(1) }
    val queue = ArrayDeque(roots.map { it.id })
    val visible = linkedSetOf<String>()
    while (visible.size < limit && queue.isNotEmpty()) {
        val current = queue.removeFirst()
        if (visible.add(current)) queue += neighbours[current].orEmpty()
    }
    return visible
}

private fun Graph.withOnly(ids: Set<String>): Graph {
    val byId = nodes.associateBy { it.id }
    return copy(
        nodes = ids.map(byId::getValue),
        edges = edges.filter { it.source in ids && it.target in ids },
    )
}
