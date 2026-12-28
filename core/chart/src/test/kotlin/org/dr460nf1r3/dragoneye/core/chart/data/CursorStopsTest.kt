package org.dr460nf1r3.dragoneye.core.chart.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CursorStopsTest {
    private val snapping = CursorStops(listOf(30, 10, 20, 90), window = 0L..50L, isSnapping = true)
    private val free = CursorStops(listOf(10, 30), window = 0L..50L, isSnapping = false)

    @Test
    fun `a snapping cursor goes to the nearest time that is visible`() {
        assertEquals(listOf(10L, 20L, 30L), listOf(0L, 16L, 80L).map { snapping.placeFor(it) })
    }

    @Test
    fun `a free cursor stays in the window`() {
        assertEquals(listOf(0L, 16L, 50L), listOf(-5L, 16L, 80L).map { free.placeFor(it) })
        assertEquals(listOf(null, 10L, 30L), listOf(9L, 10L, 50L).map { free.stopBefore(it) })
    }

    @Test
    fun `a key goes to the next time and stops at the last one`() {
        assertEquals(listOf(10L, 30L, 30L), listOf(null, 16L, 30L).map { free.after(it, isLater = true) })
        assertEquals(listOf(30L, 10L, 10L), listOf(null, 16L, 10L).map { free.after(it, isLater = false) })
    }

    @Test
    fun `without a value there is no cursor`() {
        val empty = CursorStops(listOf(90), window = 0L..50L, isSnapping = false)

        assertNull(empty.placeFor(16))
        assertNull(empty.after(null, isLater = true))
    }
}
