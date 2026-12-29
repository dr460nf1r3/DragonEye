package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import kotlin.math.ceil
import kotlin.math.round
import kotlin.math.sqrt

private const val SWEEPS = 8
private const val MOST_BEND_POINTS = 2_000
private const val WIDEST_LAYER = 8
private const val WIDTH_OF_SQUARE = 1.2f

// Lines need less space than nodes.
private const val BEND_WIDTH = 0.4f

/**
 * Layers by the longest way from a root. The nodes of a layer have the order of the mean of their neighbours, and an
 * edge that jumps over a layer has a point there, so that it goes around the nodes.
 */
internal fun layeredLayout(
    count: Int,
    links: List<Link>,
    gaps: NodeGaps,
    isDownward: Boolean,
): GraphLayout {
    val graph = LayeredGraph(count, links)
    repeat(SWEEPS) { sweep -> graph.sort(isForward = sweep % 2 == 0) }
    val slots = graph.layers.map { slotsOf(it, count) }
    val across = positions(graph, slots, gaps.across)
    val places = Array(graph.neighbours.size) { Offset.Zero }
    val ends = Array(graph.neighbours.size) { Offset.Zero }
    var row = 0
    slots.forEach { layer ->
        val rows = layer.maxOf { it.size }
        layer.forEach { slot ->
            slot.forEachIndexed { index, vertex ->
                val shift = if (index % 2 == 1) gaps.across / 2 else 0f
                places[vertex] =
                    placeOf(
                        across = across[vertex] + shift,
                        along = (row + index) * gaps.along,
                        isDownward = isDownward,
                    )
                ends[vertex] =
                    placeOf(across = across[vertex], along = (row + rows - 1) * gaps.along, isDownward = isDownward)
            }
        }
        row += rows
    }
    return GraphLayout(
        places = places.take(count),
        bends = graph.bends.mapValues { (_, bends) -> bends.flatMap { listOf(places[it], ends[it]) }.distinct() },
    )
}

private fun placeOf(
    across: Float,
    along: Float,
    isDownward: Boolean,
) = if (isDownward) Offset(x = across, y = along) else Offset(x = along, y = across)

/**
 * The nodes come first, and then a vertex for each layer that an edge jumps over. The nodes without an edge are a layer
 * of their own behind the others.
 */
private class LayeredGraph(
    count: Int,
    links: List<Link>,
) {
    val neighbours = MutableList(count) { mutableListOf<Int>() }

    /** The vertices of an edge from its source to its target. */
    val bends = mutableMapOf<Int, List<Int>>()

    val layers: List<MutableList<Int>>
    private val layerOf: MutableList<Int>

    init {
        val edges = links.withIndex().filter { (_, link) -> link.source != link.target }
        layerOf = layersOf(count, edges.map { it.value }).toMutableList()
        val linked = edges.flatMapTo(mutableSetOf()) { (_, link) -> listOf(link.source, link.target) }
        val last = (linked.maxOfOrNull { layerOf[it] } ?: -1) + 1
        for (node in 0 until count) if (node !in linked) layerOf[node] = last
        val jumps = edges.sumOf { (_, link) -> span(link).count() }
        edges.forEach { (index, link) ->
            val way = if (jumps > MOST_BEND_POINTS) emptyList() else span(link).map(::addBend)
            if (way.isNotEmpty()) bends[index] = way
            (listOf(link.source) + way).zip(way + link.target).forEach { (first, second) -> connect(first, second) }
        }
        layers = List((layerOf.maxOrNull() ?: -1) + 1) { mutableListOf() }
        layerOf.forEachIndexed { vertex, layer -> layers[layer] += vertex }
    }

    fun sort(isForward: Boolean) {
        val place = IntArray(layerOf.size)
        layers.forEach { layer -> layer.forEachIndexed { index, vertex -> place[vertex] = index } }
        val indices = if (isForward) layers.indices else layers.indices.reversed()
        indices.forEach { index ->
            val layer = layers[index]
            val means = layer.associateWith { vertex -> mean(vertex, isForward) { place[it].toFloat() } }
            layer.sortBy { means[it] ?: place[it].toFloat() }
            layer.forEachIndexed { newPlace, vertex -> place[vertex] = newPlace }
        }
    }

    /** The mean of the neighbours in the layers before, or in the ones behind. Null without a neighbour there. */
    fun mean(
        vertex: Int,
        isForward: Boolean,
        position: (Int) -> Float,
    ): Float? {
        val own = layerOf[vertex]
        val others = neighbours[vertex].filter { if (isForward) layerOf[it] < own else layerOf[it] > own }
        return if (others.isEmpty()) null else others.map(position).average().toFloat()
    }

    private fun span(link: Link): IntProgression {
        val from = layerOf[link.source]
        val to = layerOf[link.target]
        return if (from < to) from + 1 until to else from - 1 downTo to + 1
    }

    private fun addBend(layer: Int): Int {
        layerOf += layer
        neighbours += mutableListOf<Int>()
        return neighbours.lastIndex
    }

    private fun connect(
        first: Int,
        second: Int,
    ) {
        neighbours[first] += second
        neighbours[second] += first
    }
}

// A layer with many nodes has them in columns, because one line of them would be too wide to read.
private fun slotsOf(
    layer: List<Int>,
    count: Int,
): List<List<Int>> {
    val nodes = layer.count { it < count }
    val columns = maxOf(a = WIDEST_LAYER, b = ceil(sqrt(nodes.toFloat()) * WIDTH_OF_SQUARE).toInt())
    val rows = ceil(nodes / columns.toFloat()).toInt()
    if (rows <= 1) return layer.map(::listOf)
    val slots = mutableListOf<List<Int>>()
    var open = -1
    layer.forEach { vertex ->
        if (vertex < count && open >= 0 && slots[open].size < rows) {
            slots[open] += vertex
        } else {
            if (vertex < count) open = slots.size
            slots += listOf(vertex)
        }
    }
    return slots
}

// Moves each vertex to the mean of its neighbours, as far as the order and the [gap] permit it.
private fun positions(
    graph: LayeredGraph,
    slots: List<List<List<Int>>>,
    gap: Float,
): FloatArray {
    val positions = FloatArray(graph.neighbours.size)
    val nodes = graph.neighbours.size - graph.bends.values.sumOf { it.size }

    fun place(
        layer: List<List<Int>>,
        wanted: (Int) -> Float,
    ) {
        val offsets = offsetsOf(layer.map { if (it.first() < nodes) gap else gap * BEND_WIDTH })
        val means = layer.mapIndexed { index, slot -> slot.map(wanted).average().toFloat() - offsets[index] }
        ascending(means).forEachIndexed { index, start ->
            layer[index].forEach { positions[it] = start + offsets[index] }
        }
    }

    slots.forEach { layer -> place(layer) { 0f } }
    repeat(SWEEPS) { sweep ->
        val isForward = sweep % 2 == 0
        (if (isForward) slots else slots.asReversed()).forEach { layer ->
            place(layer) { vertex -> graph.mean(vertex, isForward, positions::get) ?: positions[vertex] }
        }
    }
    val start = positions.minOrNull() ?: 0f
    return FloatArray(positions.size) { round(positions[it] - start) }
}

// The middle of each slot if they are next to each other.
private fun offsetsOf(widths: List<Float>): List<Float> {
    var end = 0f
    return widths.map { width ->
        end += width
        end - width / 2
    }
}

// The ascending numbers that are nearest to the [values]: a group in the wrong order gets its mean.
private fun ascending(values: List<Float>): List<Float> {
    val sums = ArrayDeque<Float>()
    val sizes = ArrayDeque<Int>()
    values.forEach { value ->
        var sum = value
        var size = 1
        while (sizes.isNotEmpty() && sums.last() / sizes.last() >= sum / size) {
            sum += sums.removeLast()
            size += sizes.removeLast()
        }
        sums += sum
        sizes += size
    }
    return sums.zip(sizes).flatMap { (sum, size) -> List(size) { sum / size } }
}
