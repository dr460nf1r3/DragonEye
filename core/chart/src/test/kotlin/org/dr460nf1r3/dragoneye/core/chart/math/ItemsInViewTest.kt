package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

class ItemsInViewTest {
    @Test
    fun `a long row has the items in view and one more at each end`() {
        assertEquals(0..4, itemsInView(from = 0, length = 300, step = 100, count = 60))
        assertEquals(19..24, itemsInView(from = 2_050, length = 300, step = 100, count = 60))
        assertEquals(55..59, itemsInView(from = 5_692, length = 300, step = 100, count = 60))
    }

    @Test
    fun `a short row is complete`() {
        assertEquals(0..24, itemsInView(from = 0, length = 300, step = 100, count = 25))
    }
}
