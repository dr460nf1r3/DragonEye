package org.dr460nf1r3.dragoneye.core.diagram.geomap

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NEAR = 0.02f

class HeatGridTest {
    @Test
    fun `a row is warm in its middle and cold at its edge`() {
        val grid = heatOf(listOf(Offset(x = 10.5f, y = 10.5f) to 1f), reach = 5f, blur = 4f)

        assertEquals(1f, grid.warmthAt(column = 10, row = 10), NEAR)
        assertEquals(0.25f, grid.warmthAt(column = 14, row = 10), NEAR)
        assertEquals(0f, grid.warmthAt(column = 16, row = 10), NEAR)
        assertEquals(grid.warmthAt(column = 10, row = 13), grid.warmthAt(column = 7, row = 10), NEAR)
    }

    @Test
    fun `a weight makes a row colder, and rows next to each other are warmer`() {
        fun warmth(vararg weights: Float) =
            heatOf(weights.map { Offset(x = 7.5f, y = 10.5f) to it }, reach = 5f, blur = 5f)
                .warmthAt(column = 10, row = 10)

        assertTrue("${warmth(0.5f)}", warmth(0.5f) < warmth(1f) && warmth(0.5f) > 0f)
        assertEquals(0f, warmth(0f), NEAR)
        assertEquals(1 - (1 - warmth(1f)) * (1 - warmth(1f)), warmth(1f, 1f), NEAR)
    }

    @Test
    fun `the warmth of two places next to each other adds up`() {
        val places = listOf(Offset(x = 7.5f, y = 10.5f), Offset(x = 13.5f, y = 10.5f)).map { it to 1f }
        val single = heatOf(places.take(1), reach = 5f, blur = 5f).warmthAt(column = 10, row = 10)

        val both = heatOf(places, reach = 5f, blur = 5f).warmthAt(column = 10, row = 10)

        assertEquals(1 - (1 - single) * (1 - single), both, NEAR)
    }

    @Test
    fun `a row outside of the window still warms its edge`() {
        val grid =
            heatOf(listOf(Offset(x = -2.5f, y = 5.5f) to 1f, Offset(x = -90f, y = 5f) to 1f), reach = 5f, blur = 5f)

        assertTrue(grid.warmthAt(column = 0, row = 5) > 0.2f)
        assertEquals(0f, grid.warmthAt(column = 4, row = 5), NEAR)
    }

    private fun HeatGrid.warmthAt(
        column: Int,
        row: Int,
    ) = warmth[row * columns + column]

    private fun heatOf(
        rows: List<Pair<Offset, Float>>,
        reach: Float,
        blur: Float,
    ) = HeatGrid(columns = 21, rows = 21).apply {
        rows.forEach { (at, weight) -> add(at, weight) }
        spread(reach = reach, blur = blur)
    }
}
