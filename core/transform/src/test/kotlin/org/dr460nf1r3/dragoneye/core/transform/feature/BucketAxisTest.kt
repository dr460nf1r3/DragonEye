package org.dr460nf1r3.dragoneye.core.transform.feature

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BucketAxisTest {
    @Test
    fun `a size that is too small for the numbers is not used`() {
        listOf(1e-300, Double.MIN_VALUE).forEach { size ->
            val axis = BucketAxis(lowest = 1.0, highest = 1.0, size = size)

            assertEquals(1L, axis.count)
            assertEquals(0, axis.placeOf(1.0))
            assertEquals(1.0, axis.limitAt(0), 1e-9)
        }
    }

    @Test
    fun `the count of the buckets of a wide range is not more than a list can have`() {
        val count = BucketAxis(lowest = 0.1, highest = 1e13, size = 0.1).count

        assertEquals(Int.MAX_VALUE.toLong(), count)
        assertTrue(count * count > 0)
    }
}
