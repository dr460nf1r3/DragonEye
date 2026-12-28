package org.dr460nf1r3.dragoneye.core.chart.math

import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.junit.Assert.assertEquals
import org.junit.Test

class BarStacksTest {
    @Test
    fun `bars next to each other start at zero`() {
        assertEquals(listOf(0.0 to 2.0, 0.0 to -1.0), extents(Mode.NONE, 2.0, -1.0))
    }

    @Test
    fun `values above and below zero have stacks of their own`() {
        assertEquals(
            listOf(0.0 to 2.0, 0.0 to -1.0, 2.0 to 5.0, -1.0 to -5.0),
            extents(Mode.NORMAL, 2.0, -1.0, 3.0, -4.0),
        )
    }

    @Test
    fun `in percent each stack is a whole`() {
        assertEquals(
            listOf(0.0 to 0.25, 0.0 to -0.5, 0.25 to 1.0, -0.5 to -1.0),
            extents(Mode.PERCENT, 1.0, -2.0, 3.0, -2.0),
        )
        assertEquals(listOf(0.0 to 0.0), extents(Mode.PERCENT, 0.0))
    }

    @Test
    fun `a missing value has no bar and no height`() {
        assertEquals(listOf(0.0 to 2.0, null, 2.0 to 3.0), extents(Mode.NORMAL, 2.0, null, 1.0))
    }

    @Test
    fun `bars of another axis are not a part of the stack`() {
        assertEquals(
            listOf(0.0 to 2.0, 0.0 to 9.0, 2.0 to 3.0),
            extents(Mode.NORMAL, 2.0, 9.0, 1.0, axes = intArrayOf(0, 1, 0)),
        )
    }

    @Test
    fun `the next category starts from zero again`() {
        val stacks = BarStacks(axes = intArrayOf(0), mode = Mode.NORMAL)
        val tops = mutableListOf<Double>()

        repeat(2) { stacks.forEach(value = { 4.0 }) { _, _, top -> tops += top } }

        assertEquals(listOf(4.0, 4.0), tops)
    }

    private fun extents(
        mode: Mode,
        vararg values: Number?,
        axes: IntArray = IntArray(values.size),
    ): List<Pair<Double, Double>?> {
        val extents = arrayOfNulls<Pair<Double, Double>>(values.size)
        BarStacks(axes, mode).forEach(value = { values[it]?.toDouble() }) { bar, base, top ->
            extents[bar] = base to top
        }
        return extents.toList()
    }
}
