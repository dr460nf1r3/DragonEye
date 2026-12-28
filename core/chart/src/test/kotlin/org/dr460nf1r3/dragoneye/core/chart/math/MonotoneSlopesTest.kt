package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonotoneSlopesTest {
    @Test
    fun `a straight line stays straight`() {
        assertEquals(listOf(2.0, 2.0, 2.0), slopesOf(0.0, 2.0, 4.0))
    }

    @Test
    fun `the curve is flat at a peak and does not go over it`() {
        assertEquals(0.0, slopesOf(0.0, 10.0, 0.0)[1], 0.0)
        assertEquals(0.0, slopesOf(0.0, 0.0, 10.0)[1], 0.0)
    }

    @Test
    fun `a steep step does not make the curve overshoot`() {
        val slopes = slopesOf(0.0, 0.1, 10.0)

        assertTrue(slopes.toString(), slopes[1] in 0.0..0.3)
    }

    @Test
    fun `works for one point and for two points at one time`() {
        assertEquals(listOf(0.0), slopesOf(5.0))
        assertEquals(listOf(0.0, 0.0), monotoneSlopes(horizontal = listOf(3.0, 3.0), vertical = listOf(1.0, 2.0)))
    }

    private fun slopesOf(vararg values: Double) =
        monotoneSlopes(horizontal = values.indices.map(Int::toDouble), vertical = values.toList())
}
