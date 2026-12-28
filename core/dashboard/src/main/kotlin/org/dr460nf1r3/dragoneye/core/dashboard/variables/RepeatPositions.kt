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
 * How far each panel moves down, because of the copies above it or because another panel is in its place.
 * Ported from public/app/features/dashboard-scene/scene/layout-default/DashboardGridItem.tsx of Grafana 13.4.0
 * (AGPL-3.0-only).
 */
internal fun offsetsOf(positions: Map<Panel, List<GridPosition>>): Map<Panel, Int> {
    val placed = mutableListOf<GridPosition>()
    return positions.entries.sortedWith(compareBy({ it.key.grid.y }, { it.key.grid.x })).associate { (panel, own) ->
        val added = positions.filterKeys { it.grid.y < panel.grid.y }.entries.sumOf { it.key.addedHeight(it.value) }
        val offset = generateSequence(added) { own.offsetAfter(placed, it) }.last()
        placed += own.map { it.movedBy(offset) }
        panel to offset
    }
}

internal fun GridPosition.movedBy(rows: Int): GridPosition = copy(y = y + rows)

// Null if the place is free.
private fun List<GridPosition>.offsetAfter(
    placed: List<GridPosition>,
    offset: Int,
): Int? =
    firstNotNullOfOrNull { own ->
        val moved = own.movedBy(offset)
        placed.find(moved::overlaps)?.run { offset + y + height - moved.y }
    }

private fun GridPosition.overlaps(other: GridPosition): Boolean =
    x < other.x + other.width && other.x < x + width && y < other.y + other.height && other.y < y + height

private fun Panel.addedHeight(positions: List<GridPosition>): Int = positions.maxOf { it.y } - grid.y
