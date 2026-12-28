package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

private val LARGE_AXIS = AxisLength(length = 400.0, minimumDistance = 15.0)

/**
 * The ranges are ported from test/asinh.mjs of uPlot, commit 638e5ae (MIT), because version 1.6.32 has no tests.
 *
 * The wrong thresholds are ported from packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.test.ts
 * of Grafana 13.4.0 (Apache-2.0).
 */
class SymmetricLogAxisTest {
    @Test
    fun `zeros have a range around them`() {
        assertEquals(Bounds(min = -1.0, max = 1.0), boundsOf(0.0, 0.0))
        assertEquals(Bounds(min = 0.0, max = 10.0), boundsOf(0.0, 10.0))
        assertEquals(Bounds(min = -10.0, max = 0.0), boundsOf(-10.0, 0.0))
    }

    @Test
    fun `ends at a power on each side of zero`() {
        assertEquals(Bounds(min = -100.0, max = 10_000.0), boundsOf(-30.0, 4000.0))
        assertEquals(Bounds(min = 1.0, max = 100.0), boundsOf(10.0, 10.0))
        assertEquals(Bounds(min = -100.0, max = -1.0), boundsOf(-10.0, -10.0))
        assertEquals(Bounds(min = -4.0, max = 16.0), boundsOf(-3.0, 9.0, base = 2))
    }

    @Test
    fun `a hard limit is the end of the axis`() {
        assertEquals(
            Bounds(min = -5.0, max = 50.0),
            axisOf(-30.0, 4000.0, limits = AxisLimits(min = -5.0, max = 50.0)).scale.bounds,
        )
        assertEquals(
            Bounds(min = -10_000.0, max = 10_000.0),
            axisOf(-30.0, 4000.0, limits = AxisLimits(isCentered = true)).scale.bounds,
        )
    }

    @Test
    fun `an axis without values or with wrong limits is usable`() {
        val usable = Bounds(min = 0.0, max = 100.0)

        assertEquals(usable, axisOf().scale.bounds)
        assertEquals(usable, axisOf(1.0, 5.0, limits = AxisLimits(min = 9.0, max = 3.0)).scale.bounds)
    }

    @Test
    fun `zero is in the middle of equal ends, and the powers have the same distance`() {
        val scale = axisOf(-1e6, 1e6).scale

        assertEquals(0.5, scale.fraction(0.0), 1e-9)
        assertEquals(1.0 - scale.fraction(1e4), scale.fraction(-1e4), 1e-9)
        assertEquals(scale.fraction(1e6) - scale.fraction(1e5), scale.fraction(1e5) - scale.fraction(1e4), 1e-6)
    }

    @Test
    fun `the threshold is the end of the linear part`() {
        val narrow = axisOf(0.0, 1000.0, threshold = 1.0).scale
        val wide = axisOf(0.0, 1000.0, threshold = 100.0).scale

        assertEquals(wide.fraction(10.0) / 10, wide.fraction(1.0), 1e-3)
        assertEquals(true, narrow.fraction(10.0) > 0.3 && wide.fraction(10.0) < 0.05)
    }

    @Test
    fun `has ticks at zero and at the powers on both sides`() {
        assertEquals(
            listOf(-100.0, -10.0, -1.0, 0.0, 1.0, 10.0, 100.0),
            axisOf(-90.0, 90.0, size = LARGE_AXIS).ticks,
        )
        assertEquals(listOf(0.0, 1.0, 2.0, 4.0, 8.0), axisOf(0.0, 7.0, base = 2, size = LARGE_AXIS).ticks)
    }

    @Test
    fun `leaves out the ticks that are too close`() {
        val axis = axisOf(-1e12, 1e12)

        assertEquals(axis.ticks.sorted(), axis.ticks)
        assertEquals(true, 0.0 in axis.ticks)
        val places = axis.ticks.map { axis.scale.fraction(it) * MEDIUM_AXIS.length }
        assertEquals(true, places.zipWithNext { below, above -> above - below }.min() >= MEDIUM_AXIS.minimumDistance)
        assertEquals(axis.ticks.map { it + 0.0 }, axis.ticks.reversed().map { -it + 0.0 })
    }

    @Test
    fun `the linear part has even ticks`() {
        assertEquals(
            listOf(-0.1, -0.05, 0.0, 0.05, 0.1),
            axisOf(-0.08, 0.08, limits = AxisLimits(min = -0.1, max = 0.1)).ticks,
        )
    }

    @Test
    fun `a threshold that cannot be one is ignored`() {
        val standard = axisOf(0.0, 1000.0, threshold = 1.0).scale

        listOf(-0.1, 0.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { wrong ->
            val scale = axisOf(0.0, 1000.0, threshold = wrong).scale
            assertEquals("$wrong", standard.bounds to standard.fraction(5.0), scale.bounds to scale.fraction(5.0))
        }
    }

    private fun boundsOf(
        vararg values: Double,
        base: Int = 10,
    ) = axisOf(*values, base = base).scale.bounds

    private fun axisOf(
        vararg values: Double,
        limits: AxisLimits = AxisLimits(),
        base: Int = 10,
        threshold: Double = 1.0,
        size: AxisLength = MEDIUM_AXIS,
    ) = symmetricLogAxis(
        values = values.asSequence(),
        limits = limits,
        size = size,
        base = base,
        linearThreshold = threshold,
    )
}
