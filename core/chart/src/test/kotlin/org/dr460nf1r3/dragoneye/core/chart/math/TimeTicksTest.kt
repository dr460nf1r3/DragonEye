package org.dr460nf1r3.dragoneye.core.chart.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

// Has room for five labels.
private val PHONE_AXIS = AxisLength(length = 300.0, minimumDistance = 60.0)

class TimeTicksTest {
    @Test
    fun `are at round times`() {
        val ticks = ticksOf("2026-03-10T10:03:00Z", Duration.ofMinutes(15), ZoneOffset.UTC)

        assertEquals(listOf("10:05", "10:10", "10:15"), ticks.localTimes(ZoneOffset.UTC))
        assertEquals(TimeDetail.MINUTE, ticks.detail)
    }

    @Test
    fun `are round in a zone with half an hour`() {
        val kolkata = ZoneId.of("Asia/Kolkata")

        assertEquals(
            listOf("16:00", "17:00", "18:00", "19:00", "20:00"),
            ticksOf("2026-03-10T10:03:00Z", Duration.ofHours(5), kolkata).localTimes(kolkata),
        )
    }

    @Test
    fun `stay at round hours after a clock change`() {
        val berlin = ZoneId.of("Europe/Berlin")

        listOf("2026-03-28T20:00:00Z", "2026-10-24T20:00:00Z").forEach { start ->
            val times = ticksOf(start, Duration.ofHours(24), berlin).localTimes(berlin)

            assertTrue(times.toString(), times.all { LocalTime.parse(it).hour % 6 == 0 && it.endsWith(":00") })
            assertEquals(times.toString(), 4, times.size)
        }
    }

    @Test
    fun `do not repeat when the clock skips an hour`() {
        val berlin = ZoneId.of("Europe/Berlin")
        val ticks = ticksOf("2026-03-29T00:00:00Z", Duration.ofHours(4), berlin)

        assertEquals(ticks.times.distinct(), ticks.times)
        assertEquals(listOf("01:00", "03:00", "04:00", "05:00", "06:00"), ticks.localTimes(berlin))
    }

    @Test
    fun `are the first days of the months for a year`() {
        val ticks = ticksOf("2025-11-20T00:00:00Z", Duration.ofDays(365), ZoneOffset.UTC)

        assertEquals(TimeDetail.MONTH, ticks.detail)
        assertTrue(ticks.times.all { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).dayOfMonth == 1 })
        assertTrue(ticks.times.size in 3..7)
    }

    @Test
    fun `are few for each length of the window`() {
        val lengths = listOf(50L, 900, 30_000, 7_200_000, 700_000_000, 40_000_000_000, 4_000_000_000_000)

        lengths.forEach { length ->
            val window = 1_700_000_000_000..1_700_000_000_000 + length
            val times = timeTicks(window, size = PHONE_AXIS, zone = ZoneOffset.UTC).times

            assertTrue("$length has ${times.size}", times.size in 2..8)
            assertTrue(times.all(window::contains))
        }
    }

    @Test
    fun `the longest time that a date can have gives few ticks`() {
        val last = 8_640_000_000_000_000
        val windows = listOf(0..last, -last..last, last - 1..last, -last..1 - last)

        windows.forEach { window ->
            val times = timeTicks(window, PHONE_AXIS, ZoneOffset.UTC).times

            assertTrue("$window: $times", times.size <= 11 && times.all(window::contains))
        }
    }

    private fun ticksOf(
        start: String,
        length: Duration,
        zone: ZoneId,
    ): TimeTicks {
        val first = Instant.parse(start).toEpochMilli()
        return timeTicks(first..first + length.toMillis(), size = PHONE_AXIS, zone = zone)
    }

    private fun TimeTicks.localTimes(zone: ZoneId) =
        times.map { milliseconds ->
            Instant
                .ofEpochMilli(milliseconds)
                .atZone(zone)
                .toLocalTime()
                .toString()
        }
}
