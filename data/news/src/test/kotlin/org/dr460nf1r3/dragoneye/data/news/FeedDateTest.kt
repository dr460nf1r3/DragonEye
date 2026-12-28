package org.dr460nf1r3.dragoneye.data.news

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class FeedDateTest {
    @Test
    fun `reads the dates of RSS and of Atom`() {
        listOf(
            "Thu, 10 Feb 2022 16:00:17 +0000",
            "Thu, 10 Feb 2022 16:00:17 GMT",
            "10 Feb 2022 16:00:17 GMT",
            "2022-02-10T17:00:17+01:00",
        ).forEach { assertEquals(it, EXPECTED, feedDate(it)) }
        listOf("yesterday", "", "Thu, 10 Feb 2022 16:00:17", "Thu, 99 Feb 2022 16:00:17 EST").forEach {
            assertNull(it, feedDate(it))
        }
    }

    /** RSS has the dates of RFC 822, and Java only knows GMT and numbers. */
    @Test
    fun `reads each zone that RFC 822 names`() {
        mapOf(
            "UT" to 16,
            "UTC" to 16,
            "Z" to 16,
            "gmt" to 16,
            "EST" to 11,
            "EDT" to 12,
            "CST" to 10,
            "CDT" to 11,
            "MST" to 9,
            "MDT" to 10,
            "PST" to 8,
            "PDT" to 9,
        ).forEach { (zone, hour) ->
            val clock = "$hour".padStart(length = 2, padChar = '0')
            assertEquals(zone, EXPECTED, feedDate("Thu, 10 Feb 2022 $clock:00:17 $zone"))
        }
    }

    @Test
    fun `a year of two digits is near`() {
        assertEquals(EXPECTED, feedDate("Thu, 10 Feb 22 11:00:17 EST"))
        assertEquals(Instant.parse("1999-12-31T23:59:00Z"), feedDate("31 Dec 99 23:59 GMT"))
    }

    private companion object {
        val EXPECTED: Instant = Instant.parse("2022-02-10T16:00:17Z")
    }
}
