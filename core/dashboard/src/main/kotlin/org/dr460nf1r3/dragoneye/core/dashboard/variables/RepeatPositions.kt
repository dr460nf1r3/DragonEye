package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel

private const val GRID_COLUMNS = 24

/**
 * The places of the copies of a panel. Copies next to each other have the full width of the grid, as if the panel was
 * alone in its row.
 * Ported from public/app/features/dashboard/state/DashboardModel.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun Panel.positionsOf(copies: Int): List<GridPosition> {
    val columns = copies.coerceAtMost(repeatLayout.perRow)
    return List(copies) { index ->
        if (repeatLayout.isVertical) {
            grid.copy(y = grid.y + index * grid.height)
        } else {
            val column = index % columns
            val start = column * GRID_COLUMNS / columns
            val end = (column + 1) * GRID_COLUMNS / columns
            grid.copy(x = start, y = grid.y + index / columns * grid.height, width = end - start)
        }
    }
}

/**
 * How far the copies push the panels below them.
 * Ported from public/app/features/dashboard-scene/scene/layout-default/DashboardGridItem.tsx of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun Panel.addedHeight(positions: List<GridPosition>): Int = positions.maxOf { it.y } - grid.y
