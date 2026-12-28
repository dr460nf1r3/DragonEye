package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from public/app/plugins/panel/barchart/distribute.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class DistributionTest {
    @Test
    fun `the space is between the items`() {
        assertSlots(listOf(0.0 to 0.25, 0.75 to 0.25), Distribution.BETWEEN.slots(count = 2, share = 0.5))
        assertSlots(listOf(0.0 to 0.2, 0.4 to 0.2, 0.8 to 0.2), Distribution.BETWEEN.slots(count = 3, share = 0.6))
    }

    @Test
    fun `half of the space of an item is on each side of it`() {
        assertSlots(listOf(0.125 to 0.25, 0.625 to 0.25), Distribution.AROUND.slots(count = 2, share = 0.5))
        assertSlots(listOf(0.15 to 0.7), Distribution.AROUND.slots(count = 1, share = 0.7))
    }

    @Test
    fun `one item has no gap`() {
        assertSlots(listOf(0.0 to 0.5), Distribution.BETWEEN.slots(count = 1, share = 0.5))
    }

    @Test
    fun `items without space touch each other`() {
        assertSlots(listOf(0.0 to 0.5, 0.5 to 0.5), Distribution.BETWEEN.slots(count = 2, share = 1.0))
    }

    private fun assertSlots(
        expected: List<Pair<Double, Double>>,
        slots: List<Slot>,
    ) {
        assertEquals(expected.size, slots.size)
        expected.zip(slots).forEach { (wanted, slot) ->
            assertEquals(wanted.first, slot.start, 1e-9)
            assertEquals(wanted.second, slot.size, 1e-9)
        }
    }
}
