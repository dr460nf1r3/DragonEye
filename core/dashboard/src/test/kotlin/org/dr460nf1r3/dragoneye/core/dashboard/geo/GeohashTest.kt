package org.dr460nf1r3.dragoneye.core.dashboard.geo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The first case is ported from public/app/features/geo/format/geohash.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class GeohashTest {
    @Test
    fun `a geohash is the middle of its area`() {
        assertEquals(GeoPoint(longitude = -122.01416015625, latitude = 36.97998046875), geohashPoint("9q94r"))
        assertEquals(GeoPoint(longitude = -73.98193359375, latitude = 40.71533203125), geohashPoint("dr5rs"))
    }

    @Test
    fun `another text is no place`() {
        assertNull(geohashPoint(""))
        assertNull(geohashPoint("Berlin a"))
    }
}
