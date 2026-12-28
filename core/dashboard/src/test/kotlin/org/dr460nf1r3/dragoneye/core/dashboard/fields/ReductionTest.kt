package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation.Standard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Random

/**
 * Some cases are ported from packages/grafana-data/src/transformations/fieldReducer.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class ReductionTest {
    private val values = listOf(4.0, null, -2.0, Double.NaN, 1.0, null)

    @Test
    fun `skips the missing values`() {
        val expected =
            mapOf(
                Standard.LAST_NOT_NULL to 1.0,
                Standard.FIRST_NOT_NULL to 4.0,
                Standard.MEAN to 1.0,
                Standard.MEDIAN to 1.0,
                Standard.MIN to -2.0,
                Standard.MIN_ABOVE_ZERO to 1.0,
                Standard.MAX to 4.0,
                Standard.SUM to 3.0,
                Standard.COUNT to 4.0,
                Standard.COUNT_ALL to 6.0,
                Standard.RANGE to 6.0,
                Standard.DIFFERENCE to -3.0,
                Standard.DIFFERENCE_PERCENT to -75.0,
            )

        assertEquals(expected, expected.mapValues { (calculation, _) -> reduce(values, calculation) })
    }

    @Test
    fun `the first and the last value can be missing`() {
        val holes = listOf(null, 200.0, null)

        assertNull(reduce(holes, Standard.LAST))
        assertNull(reduce(holes, Standard.FIRST))
        assertEquals(4.0, reduce(values, Standard.FIRST))
        assertEquals(0.0, reduce(holes, Standard.DIFFERENCE_PERCENT))
    }

    @Test
    fun `missing values have a count and a sum but nothing else`() {
        val zero = setOf(Standard.SUM, Standard.COUNT, Standard.DELTA, Standard.CHANGE_COUNT, Standard.DISTINCT_COUNT)
        val others = Standard.entries - zero - Standard.COUNT_ALL

        listOf(emptyList(), listOf(null, null)).forEach { missing ->
            assertEquals(List(zero.size) { 0.0 }, zero.map { reduce(missing, it) })
            assertEquals(missing.size.toDouble(), reduce(missing, Standard.COUNT_ALL))
            (others + Calculation.Percentile(percent = 50)).forEach { assertNull(it.toString(), reduce(missing, it)) }
        }
    }

    @Test
    fun `only the first and the last value can be NaN`() {
        val notNumbers = listOf(Double.NaN, null, Double.NaN)

        assertEquals(Double.NaN, reduce(notNumbers, Standard.LAST))
        assertEquals(Double.NaN, reduce(notNumbers, Standard.FIRST))
        assertNull(reduce(notNumbers, Standard.LAST_NOT_NULL))
        assertNull(reduce(notNumbers, Standard.FIRST_NOT_NULL))
    }

    @Test
    fun `calculates the variance of all values`() {
        assertEquals(25.0, reduce(listOf(10.0, 20.0), Standard.VARIANCE))
        assertEquals(5.0, reduce(listOf(10.0, null, 20.0), Standard.STANDARD_DEVIATION))
    }

    @Test
    fun `counts the changes and the different values`() {
        val steps = listOf(1.0, 2.0, null, 2.0, 3.0, 1.0)

        assertEquals(3.0, reduce(steps, Standard.CHANGE_COUNT))
        assertEquals(3.0, reduce(steps, Standard.DISTINCT_COUNT))
    }

    @Test
    fun `the step is the smallest increase`() {
        assertEquals(100.0, reduce(listOf(100.0, 200.0, 350.0, 450.0), Standard.STEP))
        assertNull(reduce(listOf(100.0), Standard.STEP))
    }

    @Test
    fun `the delta of a counter leaves out its reset`() {
        assertEquals(300.0, reduce(listOf(100.0, 200.0, 300.0, 400.0), Standard.DELTA))
        assertEquals(4.0, reduce(listOf(67.0, 71.0, 66.0), Standard.DELTA))
        assertEquals(5.0, reduce(listOf(1.0, 3.0, 0.0, 2.0, 5.0), Standard.DELTA))
    }

    @Test
    fun `an even number of values has a median between two of them`() {
        assertEquals(2.5, reduce(listOf(3.0, null, 2.0, 1.0, 4.0), Standard.MEDIAN))
    }

    @Test
    fun `calculates each percentile`() {
        val hundred = List(101) { it.toDouble() }.shuffled(Random(1))

        (1..99).forEach { percent ->
            assertEquals(percent.toDouble(), reduce(hundred, Calculation.Percentile(percent)))
        }
        assertEquals(2.0, reduce(listOf(1.0, 2.0), Calculation.Percentile(percent = 50)))
    }
}
