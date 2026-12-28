package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryPlacesTest {
    private val places = CategoryPlaces(count = 4)

    @Test
    fun `a finger anywhere on a category finds it`() {
        (0..3).forEach { index ->
            val middle = places.placeOf(index)
            assertEquals(index, places.indexAt(middle))
            assertEquals(index, places.indexAt(middle - places.width / 2))
            assertEquals(index, places.indexAt(middle + places.width / 2 - 1))
        }
    }

    @Test
    fun `the window has the whole width of each category`() {
        assertEquals(4 * places.width, places.window.last - places.window.first)
        assertEquals(0, places.indexAt(places.window.first))
        assertEquals(3, places.indexAt(places.window.last))
        assertEquals(0..3, places.indicesIn(places.window))
        assertEquals(1..2, places.indicesIn(places.placeOf(1)..places.placeOf(2)))
    }

    @Test
    fun `the zoom ends at one category`() {
        assertEquals(
            places.width,
            zoom(window = places.window, factor = 1e6, focus = 0.5, reach = places.reach).run { last - first },
        )
    }
}
