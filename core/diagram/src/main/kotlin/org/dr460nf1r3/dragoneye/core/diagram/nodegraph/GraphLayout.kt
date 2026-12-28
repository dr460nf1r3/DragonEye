package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset

private const val GRID_COLUMN = 120f
private const val GRID_ROW = 140f
private const val GRID_MARGIN = 120f
private const val GRID_SPACE = 140f

/** Where the nodes are, in their order, and the points between the ends of an edge that goes around other nodes. */
internal data class GraphLayout(
    val places: List<Offset>,
    val bends: Map<Int, List<Offset>> = emptyMap(),
)

/** Ported from public/app/plugins/panel/nodeGraph/layout.ts of Grafana 13.4.0 (AGPL-3.0-only). */
internal fun gridLayout(
    count: Int,
    width: Float,
): GraphLayout {
    val columns =
        ((width - GRID_MARGIN) / GRID_SPACE).toInt().coerceIn(minimumValue = 1, maximumValue = count.coerceAtLeast(1))
    val middle = (columns - 1) * GRID_COLUMN / 2
    return GraphLayout(
        List(count) { index ->
            Offset(x = index % columns * GRID_COLUMN - middle, y = index / columns * GRID_ROW - GRID_COLUMN / 2)
        },
    )
}
