package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveTest {
    private val corner = listOf(Offset.Zero, Offset(x = 100f, y = 0f), Offset(x = 100f, y = 100f))

    @Test
    fun `a line without a corner stays straight`() {
        assertEquals(corner.take(2), curveOf(corner.take(2)))
    }

    @Test
    fun `a corner becomes a curve between the same ends`() {
        val curve = curveOf(corner)

        assertEquals(corner.first() to corner.last(), curve.first() to curve.last())
        assertTrue(corner[1] !in curve)
        val turns = curve.zipWithNext { from, to -> to - from }
        assertTrue("Each piece goes to the right and down", turns.all { it.x >= 0 && it.y >= 0 })
    }

    @Test
    fun `a line loses its ends`() {
        val line = listOf(Offset.Zero, Offset(x = 50f, y = 0f), Offset(x = 100f, y = 0f))

        assertEquals(listOf(Offset(x = 60f, y = 0f), Offset(x = 80f, y = 0f)), line.cut(start = 60f, end = 20f))
        assertEquals(
            listOf(Offset(x = 10f, y = 0f), Offset(x = 50f, y = 0f), Offset(x = 90f, y = 0f)),
            line.cut(start = 10f, end = 10f),
        )
        assertEquals(emptyList<Offset>(), line.cut(start = 60f, end = 60f))
        assertEquals(Offset(x = 50f, y = 0f), line.pointAt(share = 0.5f))
    }
}
