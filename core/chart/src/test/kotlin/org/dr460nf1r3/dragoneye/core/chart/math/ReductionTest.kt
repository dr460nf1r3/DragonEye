package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions.Calculation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReductionTest {
    private val values = listOf(4.0, null, -2.0, Double.NaN, 1.0, null)

    @Test
    fun `skips the missing values`() {
        assertEquals(1.0, reduce(values, Calculation.LAST_NOT_NULL))
        assertEquals(1.0, reduce(values, Calculation.MEAN))
        assertEquals(-2.0, reduce(values, Calculation.MIN))
        assertEquals(4.0, reduce(values, Calculation.MAX))
        assertEquals(3.0, reduce(values, Calculation.SUM))
    }

    @Test
    fun `the last value can be missing`() {
        assertNull(reduce(values, Calculation.LAST))
    }

    @Test
    fun `has no value if all are missing, except that a sum is zero`() {
        listOf(emptyList(), listOf(null, null)).forEach { missing ->
            assertEquals(0.0, reduce(missing, Calculation.SUM))
            (Calculation.entries - Calculation.SUM).forEach { assertNull(reduce(missing, it)) }
        }
    }

    @Test
    fun `only the last value can be NaN`() {
        val notNumbers = listOf(null, Double.NaN)

        assertEquals(Double.NaN, reduce(notNumbers, Calculation.LAST))
        assertNull(reduce(notNumbers, Calculation.LAST_NOT_NULL))
    }
}
