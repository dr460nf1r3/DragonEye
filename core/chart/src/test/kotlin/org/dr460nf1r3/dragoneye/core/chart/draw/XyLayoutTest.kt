package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.junit.Assert.assertEquals
import org.junit.Test

private const val REACH = 24f

class XyLayoutTest {
    private val marks = mapOf(0L to mark(x = 100f, radius = 3f), 1L to mark(x = 300f, radius = 60f))

    @Test
    fun `a finger beside a small point touches it`() {
        assertEquals(0L, marks.nearestTo(Offset(x = 120f, y = 0f), REACH))
        assertEquals(null, marks.nearestTo(Offset(x = 130f, y = 0f), REACH))
    }

    @Test
    fun `a large point is touched on its whole area`() {
        assertEquals(1L, marks.nearestTo(Offset(x = 350f, y = 0f), REACH))
        assertEquals(null, marks.nearestTo(Offset(x = 365f, y = 0f), REACH))
    }

    @Test
    fun `a finger that touches two points selects the nearest one`() {
        val near = mapOf(0L to mark(x = 100f, radius = 3f), 1L to mark(x = 120f, radius = 3f))

        assertEquals(0L, near.nearestTo(Offset(x = 105f, y = 0f), REACH))
        assertEquals(1L, near.nearestTo(Offset(x = 115f, y = 0f), REACH))
    }

    private fun mark(
        x: Float,
        radius: Float,
    ) = XyMark(center = Offset(x = x, y = 0f), radius = radius, color = ChartColor.Slot(0))
}
