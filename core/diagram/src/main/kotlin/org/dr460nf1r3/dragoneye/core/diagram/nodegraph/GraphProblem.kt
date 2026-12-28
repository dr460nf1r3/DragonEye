package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.runtime.Immutable

/** Why Grafana does not draw a graph with this data. */
@Immutable
internal sealed interface GraphProblem : GraphResult {
    data class MissingField(
        val frame: String,
        val field: String,
    ) : GraphProblem

    /** The edges that have an end without a node. Only the first ones are in the [examples]. */
    data class MissingNodes(
        val edges: Int,
        val examples: List<Example>,
    ) : GraphProblem {
        /** The [nodes] are the source and the target, as far as they are missing. */
        data class Example(
            val edge: String,
            val nodes: List<String>,
        )
    }

    /** Some nodes have a place and others do not. */
    data object MixedPlaces : GraphProblem
}
