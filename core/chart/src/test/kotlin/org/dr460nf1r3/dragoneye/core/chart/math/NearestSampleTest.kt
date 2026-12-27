package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearestSampleTest {
    @Test
    fun `is the closer one of two samples`() {
        val samples = samplesOf(1.0, 2.0, 3.0)

        assertEquals(10L, samples.nearest(14)?.time)
        assertEquals(20L, samples.nearest(16)?.time)
    }

    @Test
    fun `is the end of the series outside of it`() {
        val samples = samplesOf(1.0, 2.0, 3.0)

        assertEquals(0L, samples.nearest(-500)?.time)
        assertEquals(20L, samples.nearest(500)?.time)
        assertNull(emptyList<TimedValue<Double>>().nearest(5))
    }

    @Test
    fun `the cursor skips a missing value that is close to another one`() {
        val samples = samplesOf(1.0, null, 3.0)

        assertEquals(1.0, samples.valueNear(4, distance = 5))
        assertNull(samples.valueNear(11, distance = 5))
        assertEquals(3.0, samples.valueNear(11, distance = 9))
        assertNull(samples.valueNear(60, distance = 9))
    }
}
