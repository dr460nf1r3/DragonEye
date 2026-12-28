package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.junit.Assert.assertEquals
import org.junit.Test

private const val REACH = 24f

class VisibleMarksTest {
    private val marks =
        VisibleMarks(first = 7, marks = listOf(mark(x = 100f, radius = 3f), mark(x = 300f, radius = 60f)))

    @Test
    fun `a finger beside a small point touches it`() {
        assertEquals(7L, marks.nearestTo(Offset(x = 120f, y = 0f), REACH))
        assertEquals(null, marks.nearestTo(Offset(x = 130f, y = 0f), REACH))
    }

    @Test
    fun `a large point is touched on its whole area`() {
        assertEquals(8L, marks.nearestTo(Offset(x = 350f, y = 0f), REACH))
        assertEquals(null, marks.nearestTo(Offset(x = 365f, y = 0f), REACH))
    }

    @Test
    fun `a finger that touches two points selects the nearest one`() {
        val near = VisibleMarks(first = 7, marks = listOf(mark(x = 100f, radius = 3f), mark(x = 120f, radius = 3f)))

        assertEquals(7L, near.nearestTo(Offset(x = 105f, y = 0f), REACH))
        assertEquals(8L, near.nearestTo(Offset(x = 115f, y = 0f), REACH))
    }

    @Test
    fun `a selected point outside the visible part has no mark`() {
        assertEquals(listOf(null, 100f, 300f, null), listOf(6L, 7L, 8L, 9L).map { marks.markAt(it)?.run { center.x } })
    }

    private fun mark(
        x: Float,
        radius: Float,
    ) = XyMark(center = Offset(x = x, y = 0f), radius = radius, color = ChartColor.Slot(0))
}
