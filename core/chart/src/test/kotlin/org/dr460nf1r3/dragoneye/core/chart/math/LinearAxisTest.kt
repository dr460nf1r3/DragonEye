package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The expected ranges are the results of the function rangeNum of uPlot 1.6.32 (MIT) with the options of Grafana.
 *
 * Some cases are ported from packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class LinearAxisTest {
    @Test
    fun `has the range that uPlot gives`() {
        val expected =
            listOf(
                listOf(12.0, 87.0) to listOf(4.0, 95.0),
                listOf(0.0, 100.0) to listOf(0.0, 110.0),
                listOf(1000.0, 1004.0) to listOf(999.6, 1004.4),
                listOf(0.1, 90.0) to listOf(0.0, 99.0),
                listOf(-32.0, 31.0) to listOf(-39.0, 38.0),
                listOf(-95.0, -5.0) to listOf(-104.0, 0.0),
                listOf(5.0) to listOf(0.0, 10.0),
                listOf(-5.0) to listOf(-10.0, 0.0),
                listOf(0.0) to listOf(0.0, 100.0),
                listOf(1e-9, 3e-9) to listOf(8e-10, 3.2e-9),
                listOf(89.69999999999999, 89.7) to listOf(0.0, 180.0),
                listOf(1e16, 1.0000000000000002e16) to listOf(0.0, 2e16),
                listOf(0.42, 0.47) to listOf(0.415, 0.475),
                listOf(3e9, 8e9) to listOf(2.5e9, 8.5e9),
                listOf(1e300) to listOf(0.0, 2e300),
                listOf(-1.0, 0.0) to listOf(-1.1, 0.0),
            )

        assertEquals(expected, expected.map { (values, _) -> values to axisOf(values).ends() })
    }

    @Test
    fun `goes to the soft limits unless the data is outside`() {
        val soft = AxisLimits(softMin = 0.0, softMax = 100.0)

        assertEquals(listOf(0.0, 100.0), axisOf(listOf(40.0, 60.0), soft).ends())
        assertEquals(listOf(0.0, 139.0), axisOf(listOf(40.0, 130.0), soft).ends())
        assertEquals(listOf(-17.0, 100.0), axisOf(listOf(-10.0, 60.0), soft).ends())
    }

    @Test
    fun `keeps the hard limits exactly`() {
        val axis = axisOf(listOf(12.0, 250.0), AxisLimits(min = 7.0, max = 93.0))

        assertEquals(0.0, axis.scale.fraction(7.0), 0.0)
        assertEquals(0.5, axis.scale.fraction(50.0), 0.0)
        assertEquals(1.0, axis.scale.fraction(93.0), 0.0)
        assertEquals(listOf(20.0, 40.0, 60.0, 80.0), axis.ticks)
    }

    @Test
    fun `one hard limit still leaves room on the other side`() {
        assertEquals(listOf(0.0, 77.0), axisOf(listOf(50.0, 70.0), AxisLimits(min = 0.0)).ends())
    }

    @Test
    fun `survives a hard minimum above the hard maximum`() {
        assertEquals(listOf(0.0, 100.0), axisOf(listOf(1.0), AxisLimits(min = 10.0, max = 5.0)).ends())
    }

    @Test
    fun `ticks are round numbers with enough distance`() {
        assertEquals(listOf(20.0, 40.0, 60.0, 80.0), axisOf(listOf(12.0, 87.0)).ticks)
        assertEquals(listOf(-20.0, 0.0, 20.0), axisOf(listOf(-32.0, 31.0)).ticks)
        assertEquals(
            listOf(0.42, 0.43, 0.44, 0.45, 0.46, 0.47),
            axisOf(listOf(0.42, 0.47), size = AxisLength(length = 200.0, minimumDistance = 30.0)).ticks,
        )
    }

    @Test
    fun `has an axis without data`() {
        val empty = axisOf(emptyList())

        assertEquals(listOf(0.0, 110.0), empty.ends())
        assertEquals(empty, axisOf(listOf(Double.NaN, Double.POSITIVE_INFINITY)))
    }

    @Test
    fun `stays finite for the largest numbers`() {
        val axis = axisOf(listOf(-Double.MAX_VALUE, Double.MAX_VALUE))

        assertTrue(axis.ticks.toString(), axis.ticks.isNotEmpty() && axis.ticks.all(Double::isFinite))
        assertEquals(0.5, axis.scale.fraction(0.0), 1e-9)
    }

    @Test
    fun `limits that differ only in the last digit have ticks`() {
        val axis = axisOf(emptyList(), AxisLimits(min = 1e16, max = Math.nextUp(1e16)))

        assertTrue(axis.ticks.toString(), axis.ticks.size in 1..12)
    }

    @Test
    fun `whole values have no tick between them`() {
        val axis = axisOf(listOf(0.0, 2.0), AxisLimits(isWhole = true))

        assertEquals(listOf(0.0, 3.0), axis.ends())
        assertEquals(listOf(0.0, 1.0, 2.0, 3.0), axis.ticks)
    }

    @Test
    fun `uses powers of two for bytes`() {
        val gibibyte = 1024.0 * 1024 * 1024
        val axis =
            linearAxis(
                values = sequenceOf(0.0, 7.5 * gibibyte),
                limits = AxisLimits(),
                size = MEDIUM_AXIS,
                steps = TickSteps.BINARY,
            )

        assertEquals(listOf(0.0, 2.0, 4.0, 6.0, 8.0), axis.ticks.map { it / gibibyte })
    }

    @Test
    fun `zero can be in the middle`() {
        assertEquals(listOf(-4.8, 4.8), axisOf(listOf(3.0, 4.0), AxisLimits(isCentered = true)).ends())
        assertEquals(listOf(-100.0, 100.0), axisOf(listOf(0.0), AxisLimits(isCentered = true)).ends())
        assertEquals(axisOf(emptyList()), axisOf(emptyList(), AxisLimits(isCentered = true)))
    }

    @Test
    fun `values that nearly are the same have a range around them`() {
        val expected =
            mapOf(
                listOf(0.9999999, 1.0) to listOf(0.0, 2.0),
                listOf(0.9999999, 1.0000001) to listOf(0.0, 2.0),
                listOf(9.9999999, 10.0000001) to listOf(0.0, 20.0),
                listOf(-1.0, -0.9999999) to listOf(-2.0, 0.0),
            )

        assertEquals(expected, expected.mapValues { (values, _) -> axisOf(values).ends() })
        assertEquals(0.0, axisOf(listOf(0.0, 1e-7)).ends().first(), 0.0)
        assertEquals(1e-7, axisOf(listOf(0.0, 1e-7)).ends().last(), 5e-8)
        assertEquals(0.999999, axisOf(listOf(0.999999, 1.000001)).ends().first(), 5e-5)
    }

    @Test
    fun `hard limits are the ends and need no data`() {
        assertEquals(listOf(0.0, 100.0), axisOf(emptyList(), AxisLimits(min = 0.0, max = 100.0)).ends())
        assertEquals(-0.5, axisOf(listOf(0.0, 0.5), AxisLimits(min = -0.5)).ends().first(), 0.0)
        assertEquals(2.0, axisOf(listOf(0.0, 0.5), AxisLimits(max = 2.0)).ends().last(), 0.0)
    }

    @Test
    fun `the ends of whole values are whole`() {
        val ends = axisOf(listOf(1.3, 2.7), AxisLimits(isWhole = true)).ends()

        assertEquals(ends.map { Math.rint(it) }, ends)
    }

    private fun ValueAxis.ends() = listOf(scale.bounds.min, scale.bounds.max)

    private fun axisOf(
        values: List<Double>,
        limits: AxisLimits = AxisLimits(),
        size: AxisLength = MEDIUM_AXIS,
    ) = linearAxis(values.asSequence(), limits, size)
}
