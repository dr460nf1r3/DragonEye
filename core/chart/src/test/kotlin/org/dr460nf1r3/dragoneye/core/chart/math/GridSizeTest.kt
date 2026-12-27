package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

class GridSizeTest {
    @Test
    fun `fills the shape of the panel`() {
        assertEquals(GridSize(columns = 4, rows = 1), gridSize(width = 800.0, height = 200.0, count = 4))
        assertEquals(GridSize(columns = 1, rows = 3), gridSize(width = 100.0, height = 600.0, count = 3))
        assertEquals(GridSize(columns = 2, rows = 2), gridSize(width = 300.0, height = 300.0, count = 4))
        assertEquals(GridSize(columns = 3, rows = 2), gridSize(width = 360.0, height = 200.0, count = 5))
    }

    @Test
    fun `has a place for each item in any shape`() {
        listOf(1.0, 90.0, 333.0, 5000.0).forEach { width ->
            (0..30).forEach { count ->
                val (columns, rows) = gridSize(width, height = 200.0, count = count)
                assertEquals("$width with $count", true, columns * rows >= count && columns >= 1)
            }
        }
    }
}
