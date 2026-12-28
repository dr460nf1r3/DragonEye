package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel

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
 * How far each panel moves down, because of the copies above it or because another panel is in its place.
 * Ported from public/app/features/dashboard-scene/scene/layout-default/DashboardGridItem.tsx of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun offsetsOf(
    positions: Map<Panel, List<GridPosition>>,
    columns: GridColumns = GridColumns(),
): Map<Panel, Int> {
    val offsets = mutableMapOf<Panel, Int>()
    var added = 0
    val rows = positions.entries.groupBy { it.key.grid.y }
    rows.toSortedMap().values.forEach { beside ->
        beside.sortedBy { it.key.grid.x }.forEach { (panel, own) ->
            val offset = columns.freeOffset(own, added)
            own.forEach { columns.fill(it.movedBy(offset)) }
            offsets[panel] = offset
        }
        added += beside.sumOf { it.key.addedHeight(it.value) }
    }
    return offsets
}

internal fun GridPosition.movedBy(rows: Int): GridPosition = copy(y = y + rows)

// A panel without a copy has no height.
private fun Panel.addedHeight(positions: List<GridPosition>): Int = (positions.maxOfOrNull { it.y } ?: grid.y) - grid.y
