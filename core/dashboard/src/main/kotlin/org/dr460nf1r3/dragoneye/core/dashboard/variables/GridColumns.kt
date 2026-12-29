package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import java.util.TreeMap

internal const val GRID_COLUMNS = 24

/** The places of the grid that have a panel. Each column knows its full parts, so a search does not read all panels. */
internal class GridColumns {
    // The end of each full part by its start. No two parts touch each other.
    private val columns = List(GRID_COLUMNS) { TreeMap<Int, Int>() }

    /** How many times it looked into a column. */
    var looks: Int = 0
        private set

    /** The smallest number of rows from [offset] on that brings all [positions] to a free place. */
    fun freeOffset(
        positions: List<GridPosition>,
        offset: Int,
    ): Int {
        var result = offset
        var isFree = false
        while (!isFree) {
            val needed = positions.maxOfOrNull { offsetOf(it, result) } ?: result
            isFree = needed == result
            result = needed
        }
        return result
    }

    // Moving only down never leaves a panel before its end is above.
    private fun offsetOf(
        position: GridPosition,
        offset: Int,
    ): Int {
        val top = position.y + offset
        val end =
            position.columns().maxOfOrNull { column ->
                looks += 1
                columns[column].lowerEntry(top + position.height)?.value?.coerceAtLeast(top) ?: top
            }
        return (end ?: top) - position.y
    }

    fun fill(position: GridPosition) {
        if (position.height <= 0) return
        position.columns().forEach { column ->
            looks += 1
            val parts = columns[column]
            val end = position.y + position.height
            val above = parts.floorEntry(position.y)?.takeIf { it.value >= position.y }
            val below = parts.remove(end)
            parts[above?.key ?: position.y] = below ?: end
        }
    }
}

private fun GridPosition.columns(): IntRange {
    val first = x.coerceIn(minimumValue = 0, maximumValue = GRID_COLUMNS)
    val end = (x + width).coerceIn(minimumValue = 0, maximumValue = GRID_COLUMNS)
    return first..<end
}
