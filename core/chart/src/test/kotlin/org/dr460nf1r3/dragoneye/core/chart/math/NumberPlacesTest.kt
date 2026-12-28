package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberPlacesTest {
    private val linear = NumberPlaces(Bounds(min = -50.0, max = 150.0))
    private val logarithmic = NumberPlaces(Bounds(min = 1.0, max = 10_000.0), base = 10)

    @Test
    fun `each value has its place and the place has the value`() {
        listOf(-50.0, -12.3, 0.0, 33.3333, 150.0).forEach { value ->
            assertEquals(value, linear.valueAt(linear.placeOf(value) ?: -1), 1e-9)
        }
        listOf(1.0, 2.5, 100.0, 9_999.0).forEach { value ->
            assertEquals(value, logarithmic.valueAt(logarithmic.placeOf(value) ?: -1), 1e-6)
        }
    }

    @Test
    fun `the ends of the axis are the ends of the window`() {
        assertEquals(linear.window.first, linear.placeOf(-50.0))
        assertEquals(linear.window.last, linear.placeOf(150.0))
        assertEquals((linear.window.first + linear.window.last) / 2, linear.placeOf(50.0))
        assertEquals((logarithmic.window.first + logarithmic.window.last) / 2, logarithmic.placeOf(100.0))
    }

    @Test
    fun `a value that the axis cannot show has no place`() {
        assertNull(logarithmic.placeOf(0.0))
        assertNull(logarithmic.placeOf(-3.0))
        assertNull(linear.placeOf(Double.NaN))
        assertNull(linear.placeOf(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `the ticks are round numbers in the visible part`() {
        assertEquals((-2..6).map { it * 25.0 }, linear.ticksIn(linear.window))
        assertEquals(listOf(0.0, 10.0, 20.0, 30.0, 40.0), linear.ticksIn(from = -1.0, until = 41.0))
        assertEquals(listOf(1.0, 10.0, 100.0, 1_000.0, 10_000.0), logarithmic.ticksIn(logarithmic.window))
    }

    @Test
    fun `a small part of a logarithmic axis still has ticks`() {
        assertEquals(
            listOf(21.0, 22.0, 23.0, 24.0, 25.0, 26.0, 27.0, 28.0),
            logarithmic.ticksIn(from = 20.5, until = 28.5),
        )
    }

    private fun NumberPlaces.ticksIn(
        from: Double,
        until: Double,
    ) = ticksIn((placeOf(from) ?: 0)..(placeOf(until) ?: 0))

    private fun NumberPlaces.ticksIn(window: LongRange) =
        ticks(window, AxisLength(length = 400.0, minimumDistance = 50.0)).ticks
}
