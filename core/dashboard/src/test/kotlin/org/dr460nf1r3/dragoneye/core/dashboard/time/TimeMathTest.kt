package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class TimeMathTest {
    private val saturday = TimeMath(Instant.parse("2026-12-26T12:34:56.789Z"), ZoneOffset.UTC, DayOfWeek.SUNDAY)

    @Test
    fun `moves the current time by each unit`() {
        val expected =
            mapOf(
                "now" to "2026-12-26T12:34:56.789Z",
                "now-90s" to "2026-12-26T12:33:26.789Z",
                "now-5m" to "2026-12-26T12:29:56.789Z",
                "now-6h" to "2026-12-26T06:34:56.789Z",
                "now+1d" to "2026-12-27T12:34:56.789Z",
                "now-2w" to "2026-12-12T12:34:56.789Z",
                "now-1M" to "2026-11-26T12:34:56.789Z",
                "now-1Q" to "2026-09-26T12:34:56.789Z",
                "now-1y" to "2025-12-26T12:34:56.789Z",
                "now-d" to "2026-12-25T12:34:56.789Z",
                "now - 1d + 1h" to "2026-12-25T13:34:56.789Z",
            )

        assertEquals(expected, expected.mapValues { (text, _) -> saturday.start(text)?.toString() })
    }

    @Test
    fun `rounds the start down and the end up`() {
        val expected =
            mapOf(
                "now/m" to ("2026-12-26T12:34:00Z" to "2026-12-26T12:34:59.999Z"),
                "now/h" to ("2026-12-26T12:00:00Z" to "2026-12-26T12:59:59.999Z"),
                "now/d" to ("2026-12-26T00:00:00Z" to "2026-12-26T23:59:59.999Z"),
                "now/w" to ("2026-12-20T00:00:00Z" to "2026-12-26T23:59:59.999Z"),
                "now-1M/M" to ("2026-11-01T00:00:00Z" to "2026-11-30T23:59:59.999Z"),
                "now/Q" to ("2026-10-01T00:00:00Z" to "2026-12-31T23:59:59.999Z"),
                "now/y" to ("2026-01-01T00:00:00Z" to "2026-12-31T23:59:59.999Z"),
            )

        val actual =
            expected.mapValues { (text, _) -> saturday.start(text)?.toString() to saturday.end(text)?.toString() }
        assertEquals(expected, actual)
    }

    @Test
    fun `a day is not 24 hours when the clocks change`() {
        val berlin = TimeMath(Instant.parse("2026-03-29T10:00:00Z"), ZoneId.of("Europe/Berlin"), DayOfWeek.MONDAY)

        assertEquals(Instant.parse("2026-03-28T11:00:00Z"), berlin.start("now-1d"))
        assertEquals(Instant.parse("2026-03-28T10:00:00Z"), berlin.start("now-24h"))
        assertEquals(Instant.parse("2026-03-28T23:00:00Z"), berlin.start("now/d"))
        assertEquals(Instant.parse("2026-03-29T21:59:59.999Z"), berlin.end("now/d"))
    }

    @Test
    fun `reads the absolute times of a dashboard in its zone`() {
        val tokyo = TimeMath(Instant.EPOCH, ZoneId.of("Asia/Tokyo"), DayOfWeek.MONDAY)
        val expected =
            mapOf(
                "2026-12-26T12:00:00.000Z" to "2026-12-26T12:00:00Z",
                "2026-12-26T12:00:00+01:00" to "2026-12-26T11:00:00Z",
                "2026-12-26 12:00:00" to "2026-12-26T03:00:00Z",
                "2026-12-26" to "2026-12-25T15:00:00Z",
                "1766750400000" to "2025-12-26T12:00:00Z",
            )

        assertEquals(expected, expected.mapValues { (text, _) -> tokyo.start(text)?.toString() })
    }

    /** The text can come from a link or from a model. */
    @Test
    fun `refuses a time that no request can have`() {
        listOf(
            "+999999999-12-31T00:00:00Z",
            "-999999999-01-01T00:00:00Z",
            "+999999999-12-31T00:00:00Z||+1y",
            "now" + "+99999y".repeat(12_000),
        ).forEach { text ->
            assertNull(text.take(50), saturday.start(text))
        }
        assertEquals(Instant.parse("2026-12-26T12:34:56.789Z"), saturday.start("now" + "+1d-1d".repeat(5_000)))
    }

    @Test
    fun `refuses a text that is not a time`() {
        listOf(
            "",
            "yesterday",
            "now-1x",
            "now-1h-",
            "2026-13-01",
            "\u0663",
            "now-\u0663h",
            "\u0662026-12-26",
            "now -\u00a01d",
        ).forEach { text ->
            assertNull(text, saturday.start(text))
        }
    }
}
