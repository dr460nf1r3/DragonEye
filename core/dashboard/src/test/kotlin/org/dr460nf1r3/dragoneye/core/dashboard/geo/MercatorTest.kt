package org.dr460nf1r3.dragoneye.core.dashboard.geo

import org.junit.Assert.assertEquals
import org.junit.Test

private const val NEAR = 1e-6

class MercatorTest {
    @Test
    fun `the map is a square with the equator in its middle`() {
        assertEquals(listOf(0.0, 0.5, 1.0), listOf(-180.0, 0.0, 180.0).map(Mercator::xOf))
        assertEquals(0.5, Mercator.yOf(0.0), NEAR)
        assertEquals(0.0, Mercator.yOf(90.0), NEAR)
        assertEquals(1.0, Mercator.yOf(-90.0), NEAR)
    }

    /** The tile of Berlin at the zoom level 10 is 550/335, which each server of such tiles uses. */
    @Test
    fun `a place is where the maps of the web have it`() {
        assertEquals(550, (Mercator.xOf(13.4) * 1024).toInt())
        assertEquals(335, (Mercator.yOf(52.52) * 1024).toInt())
    }

    @Test
    fun `a height is a latitude again`() {
        assertEquals(52.52, Mercator.latitudeOf(Mercator.yOf(52.52)), NEAR)
    }
}
