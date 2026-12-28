package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

class ThinningTest {
    @Test
    fun `a series that the screen has space for stays as it is, with one sample on each side of the window`() {
        val samples = List(10) { sample(it * 10L, it.toDouble()) }

        assertEquals(samples, samples.thinned(0L..90L))
        assertEquals(samples.slice(3..6), samples.thinned(35L..55L))
        assertEquals(samples.slice(2..6), samples.thinned(30L..50L))
        assertEquals(emptyList<TimedValue<Extent>>(), emptyList<TimedValue<Extent>>().thinned(0L..90L))
    }

    @Test
    fun `each column keeps its ends, its spikes and a gap at its end`() {
        val values = List(100) { it % 7.0 }.toMutableList<Double?>()
        values[33] = 1000.0
        values[34] = -1000.0
        values[49] = null
        val thin = values.mapIndexed { index, value -> sample(index.toLong(), value) }.thinned(0L..100L, columns = 2)

        assertEquals(listOf(0L, 33L, 34L, 49L), thin.map { it.time }.filter { it < 50 })
        assertEquals(null, thin.single { it.time == 49L }.value)
        assertEquals(99L, thin.last().time)
    }

    private fun sample(
        time: Long,
        value: Double?,
    ) = TimedValue(time, value?.let { Extent(base = 0.0, top = it) })
}
