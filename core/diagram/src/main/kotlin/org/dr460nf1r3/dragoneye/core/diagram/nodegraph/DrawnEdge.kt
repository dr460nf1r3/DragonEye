package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.dr460nf1r3.dragoneye.core.diagram.plane.boundsOf
import org.dr460nf1r3.dragoneye.core.diagram.plane.cut

private const val STEP = 4f

// A text of a node is not wider than this.
private const val MOST_STEPS = 100
private const val ARROW = 10f
private const val SOURCE_SPACE = 5f
private const val TARGET_SPACE = 3f
private const val ARROW_SHARE = 0.9f

/**
 * The [way] goes from the middle of one node to the middle of the other one. The gaps at its ends are ported from
 * public/app/plugins/panel/nodeGraph/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class DrawnEdge(
    val id: String,
    val edge: Graph.Edge,
    val source: DrawnNode,
    val target: DrawnNode,
    way: List<Offset>,
) {
    /** The length of the arrow at the end. */
    val arrow: Float = ARROW + 2 * edge.thickness

    /** Between the rings of the nodes. Empty if they overlap. */
    val line: List<Offset> = shortened(way)
    val space: Rect =
        boundsOf(way).inflate(arrow)

    fun touches(node: String): Boolean = node == source.node.id || node == target.node.id

    private fun shortened(way: List<Offset>): List<Offset> =
        if (source == target) {
            way
        } else {
            val start = source.node.run { radius + ring / 2 } + SOURCE_SPACE
            val end = target.node.run { radius + ring / 2 } + TARGET_SPACE + ARROW_SHARE * arrow
            val line = way.cut(start, end)
            val rest = after(source.label, line).asReversed()
            after(target.label, rest).asReversed().ifEmpty { line }
        }

    // Without this, the line would cross the text below the node at its start.
    private fun after(
        label: Rect,
        line: List<Offset>,
    ): List<Offset> {
        var rest = line
        var steps = 0
        while (steps++ < MOST_STEPS && rest.firstOrNull()?.let(label::contains) == true) {
            rest = rest.cut(start = STEP, end = 0f)
        }
        return rest
    }
}
