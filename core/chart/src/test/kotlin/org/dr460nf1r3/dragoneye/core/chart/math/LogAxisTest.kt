package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The limits and the unknown base are ported from
 * packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class LogAxisTest {
    @Test
    fun `has the same distance for each power`() {
        val axis = axisOf(sequenceOf(3.0, 4500.0))

        assertEquals(listOf(1.0, 10.0, 100.0, 1000.0, 10_000.0), axis.ticks)
        assertEquals(0.5, axis.scale.fraction(100.0), 1e-9)
    }

    @Test
    fun `ends at the powers that uPlot gives`() {
        assertEquals(Bounds(min = 0.001, max = 1.0), axisOf(sequenceOf(0.002, 0.7)).scale.bounds)
        assertEquals(Bounds(min = 1.0, max = 100.0), axisOf(sequenceOf(10.0)).scale.bounds)
        assertEquals(Bounds(min = 2.0, max = 8.0), axisOf(sequenceOf(3.0, 5.0), base = 2).scale.bounds)
        assertEquals(
            Bounds(min = 0.1, max = 1000.0),
            axisOf(sequenceOf(5.0), AxisLimits(min = 0.5, max = 200.0)).scale.bounds,
        )
        assertEquals(1.0, axisOf(sequenceOf(0.2, 40.0), AxisLimits(isWhole = true)).scale.bounds.min, 0.0)
    }

    @Test
    fun `a long power has ticks between its ends`() {
        val large = AxisLength(length = 400.0, minimumDistance = 15.0)

        assertEquals(listOf(1.0, 2.0, 5.0, 10.0), axisOf(sequenceOf(2.0, 9.0)).ticks)
        assertEquals((1..10).map(Int::toDouble), axisOf(sequenceOf(2.0, 9.0), size = large).ticks)
    }

    @Test
    fun `uses the base of the dashboard`() {
        assertEquals(listOf(1.0, 2.0, 4.0, 8.0, 16.0), axisOf(sequenceOf(1.0, 16.0), base = 2).ticks)
        assertEquals(axisOf(sequenceOf(1.0, 100.0)), axisOf(sequenceOf(1.0, 100.0), base = 1))
    }

    @Test
    fun `ignores the values that have no logarithm`() {
        val axis = axisOf(sequenceOf(0.0, -5.0, Double.NaN, 10.0, 100.0))

        assertEquals(0.0, axis.scale.fraction(10.0), 1e-9)
        assertTrue(axis.scale.fraction(0.0).isNaN())
    }

    @Test
    fun `has an axis without a positive value`() {
        assertEquals(
            Bounds(min = 1.0, max = 100.0),
            axisOf(sequenceOf(-1.0, 0.0), AxisLimits(min = 0.0)).scale.bounds,
        )
    }

    @Test
    fun `leaves out powers over a wide range`() {
        val axis = axisOf(sequenceOf(1e-20, 1e20))

        assertEquals(listOf(1e-16, 1e-7, 1e2, 1e11, 1e20), axis.ticks)
    }

    @Test
    fun `a hard limit goes to the next power, and one without a logarithm does not count`() {
        val limits =
            listOf(AxisLimits(min = -5.0), AxisLimits(min = 5.0), AxisLimits(max = 50.0), AxisLimits(isWhole = true))

        assertEquals(
            limits.map { Bounds(min = 1.0, max = 100.0) },
            limits.map { axisOf(sequenceOf(2.0, 50.0), it).scale.bounds },
        )
    }

    @Test
    fun `an unknown base is ten`() {
        assertEquals(axisOf(sequenceOf(2.0, 50.0)), axisOf(sequenceOf(2.0, 50.0), base = 7))
    }

    @Test
    fun `the ends of the numbers give few ticks`() {
        listOf(2, 10).forEach { base ->
            listOf(sequenceOf(1.0, 1.5e308), sequenceOf(5e-324, 1.0), sequenceOf(5e-324, 1.5e308)).forEach { values ->
                val axis = axisOf(values, base = base)

                assertTrue("${axis.ticks}", axis.ticks.size in 2..6)
                assertTrue("${axis.scale.bounds}", axis.scale.bounds.run { min > 0 && max.isFinite() })
            }
        }
    }

    private fun axisOf(
        values: Sequence<Double>,
        limits: AxisLimits = AxisLimits(),
        base: Int = 10,
        size: AxisLength = MEDIUM_AXIS,
    ) = logAxis(values = values, limits = limits, size = size, base = base)
}
