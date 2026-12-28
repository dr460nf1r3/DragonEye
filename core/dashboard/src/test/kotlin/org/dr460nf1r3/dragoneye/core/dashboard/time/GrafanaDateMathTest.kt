package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneOffset

/** Ported from packages/grafana-data/src/datetime/datemath.test.ts of Grafana 13.4.0 (Apache-2.0). */
class GrafanaDateMathTest {
    private val anchor = "2014-01-01T06:06:06.666Z"
    private val math = mathAt(anchor)

    @Test
    fun `refuses a text with an error`() {
        val texts = listOf("", "now&1d", "now+5f", "now/2y", "now/0.5y", "now-0", "now-00", "asd")

        texts.forEach { assertNull(it, math.start(it)) }
    }

    @Test
    fun `subtracts from the current time and from a time in the text`() {
        val expected =
            mapOf(
                "-5s" to "2014-01-01T06:06:01.666Z",
                "-5m" to "2014-01-01T06:01:06.666Z",
                "-5h" to "2014-01-01T01:06:06.666Z",
                "-5d" to "2013-12-27T06:06:06.666Z",
                "-5w" to "2013-11-27T06:06:06.666Z",
                "-5M" to "2013-08-01T06:06:06.666Z",
                "-5y" to "2009-01-01T06:06:06.666Z",
            )

        assertEquals(expected, expected.mapValues { (steps, _) -> math.start("now$steps")?.toString() })
        val later = mathAt("2020-01-01T00:00:00Z")
        assertEquals(expected, expected.mapValues { (steps, _) -> later.start("$anchor||$steps")?.toString() })
    }

    @Test
    fun `rounds to the start and the end of each unit`() {
        val expected =
            mapOf(
                "s" to ("2014-01-01T06:06:06Z" to "2014-01-01T06:06:06.999Z"),
                "m" to ("2014-01-01T06:06:00Z" to "2014-01-01T06:06:59.999Z"),
                "h" to ("2014-01-01T06:00:00Z" to "2014-01-01T06:59:59.999Z"),
                "d" to ("2014-01-01T00:00:00Z" to "2014-01-01T23:59:59.999Z"),
                "1d" to ("2014-01-01T00:00:00Z" to "2014-01-01T23:59:59.999Z"),
                "w" to ("2013-12-29T00:00:00Z" to "2014-01-04T23:59:59.999Z"),
                "M" to ("2014-01-01T00:00:00Z" to "2014-01-31T23:59:59.999Z"),
                "y" to ("2014-01-01T00:00:00Z" to "2014-12-31T23:59:59.999Z"),
            )

        val actual =
            expected.mapValues { (unit, _) -> math.start("now/$unit")?.toString() to math.end("now/$unit")?.toString() }
        assertEquals(expected, actual)
    }

    @Test
    fun `rounds to a fiscal quarter and year`() {
        val july = mathAt("2023-07-05T06:06:06.666Z")

        assertEquals("2023-07-01T00:00:00Z", july.start("now/fQ")?.toString())
        assertEquals("2023-04-01T00:00:00Z", july.start("now-1Q/fQ")?.toString())
        assertEquals("2022-12-31T23:59:59.999Z", july.end("now-1y/fy")?.toString())
    }

    @Test
    fun `calculates many steps`() {
        val expected =
            mapOf(
                "-2d" to ("2014-02-05T00:00:00Z" to "2014-02-03T00:00:00Z"),
                "-2d-6h" to ("2014-02-05T00:00:00Z" to "2014-02-02T18:00:00Z"),
                "-30m-2d" to ("2014-02-05T00:00:00Z" to "2014-02-02T23:30:00Z"),
                "-2d-1d" to ("2014-02-05T00:00:00Z" to "2014-02-02T00:00:00Z"),
                "-1h-30m" to ("2014-02-05T12:00:00Z" to "2014-02-05T10:30:00Z"),
                "-1d-1h-30m" to ("2014-02-05T12:00:00Z" to "2014-02-04T10:30:00Z"),
                "-0d+8h+30m+30s" to ("2014-02-05T12:00:00Z" to "2014-02-05T20:30:30Z"),
                "+1d-6h" to ("2014-02-05T00:00:00Z" to "2014-02-05T18:00:00Z"),
                "-1w-1d" to ("2014-02-14T00:00:00Z" to "2014-02-06T00:00:00Z"),
                "-1w/w" to ("2014-02-21T00:00:00Z" to "2014-02-09T00:00:00Z"),
                " - 2d" to ("2014-02-05T00:00:00Z" to "2014-02-03T00:00:00Z"),
            )

        val actual =
            expected.mapValues { (steps, times) ->
                times.first to math.move(Instant.parse(times.first), steps, isEnd = false)?.toString()
            }
        assertEquals(expected, actual)
    }

    @Test
    fun `refuses steps without a sign or with a large number`() {
        listOf("2", "-12345678901h", "-1d+12345678901h", "-123456h").forEach { steps ->
            assertNull(steps, math.move(Instant.EPOCH, steps, isEnd = false))
        }
    }

    private fun mathAt(now: String) = TimeMath(Instant.parse(now), ZoneOffset.UTC, DayOfWeek.SUNDAY)
}
