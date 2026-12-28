package org.dr460nf1r3.dragoneye.core.chart.data

import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleColumnsTest {
    private val edges = List(101) { it * 10f }

    @Test
    fun `only the columns in view and their neighbours are there`() {
        assertEquals(0..4, visibleColumns(edges, from = 0f, length = 35f))
        assertEquals(49..54, visibleColumns(edges, from = 505f, length = 30f))
        assertEquals(95..99, visibleColumns(edges, from = 965f, length = 35f))
    }

    @Test
    fun `all columns of a small table are there`() {
        assertEquals(0..9, visibleColumns(edges.take(11), from = 50f, length = 10f))
    }
}
