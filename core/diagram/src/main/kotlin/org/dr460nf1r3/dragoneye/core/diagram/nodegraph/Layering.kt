package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

/**
 * The layer of each node: one more than the last node that leads to it. An edge of [links] that closes a circle counts
 * in the other direction.
 */
internal fun layersOf(
    count: Int,
    links: List<Link>,
): IntArray {
    val forward = withoutCircles(count, links)
    val outgoing = forward.groupBy(keySelector = { it.source }, valueTransform = { it.target })
    val waiting = IntArray(count)
    forward.forEach { waiting[it.target]++ }
    val layers = IntArray(count)
    val ready = ArrayDeque((0 until count).filter { waiting[it] == 0 })
    while (ready.isNotEmpty()) {
        val node = ready.removeFirst()
        outgoing[node].orEmpty().forEach { target ->
            layers[target] = maxOf(a = layers[target], b = layers[node] + 1)
            if (--waiting[target] == 0) ready += target
        }
    }
    return layers
}

private fun withoutCircles(
    count: Int,
    links: List<Link>,
): List<Link> {
    val visit = DepthFirst(count, links)
    val roots = (0 until count).toSet() - links.mapTo(mutableSetOf()) { it.target }
    (roots + (0 until count)).forEach(visit::from)
    return links.mapIndexed { index, link ->
        if (index in visit.closing) Link(source = link.target, target = link.source) else link
    }
}

/** Keeps its own stack, because a long chain would be too deep for calls. */
private class DepthFirst(
    count: Int,
    private val links: List<Link>,
) {
    /** The edges that lead back to a node on the way to them. */
    val closing = mutableSetOf<Int>()

    private val outgoing = links.indices.groupBy { links[it].source }
    private val seen = BooleanArray(count)
    private val onWay = BooleanArray(count)

    fun from(start: Int) {
        if (seen[start]) return
        val way = ArrayDeque<Pair<Int, Iterator<Int>>>()
        way += enter(start)
        while (way.isNotEmpty()) {
            val (node, edges) = way.last()
            if (edges.hasNext()) {
                val edge = edges.next()
                val target = links[edge].target
                when {
                    onWay[target] -> closing += edge
                    !seen[target] -> way += enter(target)
                }
            } else {
                onWay[node] = false
                way.removeLast()
            }
        }
    }

    private fun enter(node: Int): Pair<Int, Iterator<Int>> {
        seen[node] = true
        onWay[node] = true
        return node to outgoing[node].orEmpty().iterator()
    }
}
