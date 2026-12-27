package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

/** Two ticks next to each other must not have the same label. */
class StepDecimalsTest {
    @Test
    fun `a label has the decimals that its step needs`() {
        assertEquals(1, decimalsOf(0.0, 0.5, 1.0))
        assertEquals(2, decimalsOf(1.0, 1.25, 1.5))
        assertEquals(1, decimalsOf(0.1, 0.2, 0.30000000000000004))
        assertEquals(6, decimalsOf(0.0, 1e-9 + 1e-6))
    }

    @Test
    fun `whole steps need none`() {
        assertEquals(null, decimalsOf(0.0, 20.0, 40.0))
        assertEquals(null, decimalsOf(5.0))
        assertEquals(null, decimalsOf(-Double.MAX_VALUE, Double.MAX_VALUE))
    }

    private fun decimalsOf(vararg ticks: Double) =
        ValueAxis(LinearScale(Bounds(min = 0.0, max = 1.0)), ticks.toList()).stepDecimals()
}
