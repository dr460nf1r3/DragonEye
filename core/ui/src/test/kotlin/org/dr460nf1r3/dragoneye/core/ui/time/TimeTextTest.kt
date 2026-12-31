package org.dr460nf1r3.dragoneye.core.ui.time

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private val NOW = Instant.parse("2026-12-27T14:30:00Z")

@RunWith(RobolectricTestRunner::class)
class TimeTextTest {
    private val text = text()

    @Test
    fun `a moment has its date, in the zone of the text`() {
        assertEquals("Dec 27, 2026, 2:30\u202fPM", text.moment(NOW))
        assertEquals("Dec 28, 2026, 1:30\u202fAM", text(zone = ZoneId.of("Asia/Magadan")).moment(NOW))
        assertEquals("Dec 27, 2026", text.date(NOW))
        assertEquals("2:30\u202fPM", text.clock(NOW))
        assertEquals("Sunday, December 27, 2026", text.longDate(LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun `the setting of the phone decides between 12 and 24 hours, not the language`() {
        val text = text(is24Hour = true)

        assertEquals("14:30", text.clock(NOW))
        assertEquals("07:05", text.clock(LocalTime.of(7, 5)))
        assertEquals("Dec 27, 2026, 14:30", text.moment(NOW))
        assertEquals("Sat, Dec 26, 14:30", text.nearMoment(time = NOW - Duration.ofDays(1), now = NOW))
    }

    @Test
    @Config(qualifiers = "de")
    fun `a time is in the language of the app`() {
        val text = text(is24Hour = true)

        assertEquals("27. Dez. 2026, 14:30", text.moment(NOW))
        assertEquals("2 Std., 5 Min.", text.duration(Duration.ofMinutes(125)))
        assertEquals("2 Stunden, 5 Minuten", text.duration(Duration.ofMinutes(125), isShort = false))
    }

    @Test
    fun `a near moment only has the parts of the date that the reader needs`() {
        assertEquals("1:05\u202fAM", text.nearMoment(time = Instant.parse("2026-12-27T01:05:00Z"), now = NOW))
        assertEquals(
            "Sat, Dec 26, 11:59\u202fPM",
            text.nearMoment(time = Instant.parse("2026-12-26T23:59:00Z"), now = NOW),
        )
        assertEquals(
            "Fri, Jan 1, 2027, 9:00\u202fAM",
            text.nearMoment(time = Instant.parse("2027-01-01T09:00:00Z"), now = NOW),
        )
    }

    @Test
    fun `a near moment can have milliseconds`() {
        val time = Instant.parse("2026-12-27T14:30:05.007891Z")
        val yesterday = time - Duration.ofDays(1)

        assertEquals("2:30:05.007\u202fPM", text.nearMoment(time = time, now = NOW, smallest = ChronoUnit.MILLIS))
        assertEquals(
            "Sat, Dec 26, 2:30:05.007\u202fPM",
            text.nearMoment(time = yesterday, now = NOW, smallest = ChronoUnit.MILLIS),
        )
        assertEquals(
            "14:30:05.007",
            text(is24Hour = true).nearMoment(time = time, now = NOW, smallest = ChronoUnit.MILLIS),
        )
    }

    @Test
    fun `an exact moment has each digit of the time`() {
        val time = Instant.parse("2026-12-27T14:30:05.000000001Z")

        assertEquals("Dec 27, 2026, 2:30:05.000000001\u202fPM", text().moment(time, ChronoUnit.NANOS))
        assertEquals("Dec 27, 2026, 14:30:05.000000001", text(is24Hour = true).moment(time, ChronoUnit.NANOS))
    }

    @Test
    fun `the day of a near moment depends on the zone`() {
        val evening = Instant.parse("2026-12-26T23:30:00Z")

        assertEquals("12:30\u202fAM", text(zone = ZoneId.of("Europe/Berlin")).nearMoment(time = evening, now = NOW))
    }

    @Test
    fun `an age has the largest unit that fits`() {
        assertEquals("12 minutes ago", age(Duration.ofSeconds(750)))
        assertEquals("0 minutes ago", age(Duration.ofSeconds(12)))
        assertEquals("12 seconds ago", age(Duration.ofSeconds(12), smallest = ChronoUnit.SECONDS))
        assertEquals("3 days ago", age(Duration.ofDays(3)))
        assertEquals("Dec 1, 2026", age(Duration.parse("P26DT2H30M")))
    }

    @Test
    @Config(qualifiers = "de")
    fun `an age inside a sentence has a small letter in German, but a date does not change`() {
        val ages = listOf(Duration.ofMinutes(12), Duration.ofDays(1), Duration.ofDays(2), Duration.ofDays(8))

        assertEquals(
            listOf("Vor 12 Minuten", "Gestern", "Vorgestern", "19. Dez. 2026"),
            ages.map { age(it) },
        )
        assertEquals(
            listOf("vor 12 Minuten", "gestern", "vorgestern", "19. Dez. 2026"),
            ages.map { age(it, AgePosition.INSIDE) },
        )
    }

    @Test
    fun `an age inside an English sentence keeps the capital of a month`() {
        val ages = listOf(Duration.ofMinutes(12), Duration.ofDays(1), Duration.ofDays(7), Duration.ofDays(8))

        assertEquals(
            listOf("12 minutes ago", "yesterday", "Dec 20, 2026", "Dec 19, 2026"),
            ages.map { age(it, AgePosition.INSIDE) },
        )
    }

    @Test
    fun `a visit has its weekday, and its date after a week`() {
        val ages = listOf("PT-5M", "PT59S", "PT5M", "P1D", "P2D", "P6DT14H", "P6DT15H").map(Duration::parse)

        assertEquals(
            listOf("Just now", "Just now", "5 minutes ago", "Yesterday", "Friday", "Monday", "Dec 20, 2026"),
            ages.map { text.visit(time = NOW - it, now = NOW) },
        )
    }

    @Test
    fun `a server whose clock is ahead tells nothing from the future`() {
        val ahead = Duration.ofMinutes(-5)

        assertEquals("0 minutes ago", age(ahead))
        assertEquals("0 seconds ago", age(ahead, smallest = ChronoUnit.SECONDS))
        assertEquals("< 1 min", text.duration(ahead))
    }

    @Test
    fun `a duration has at most two units that follow each other`() {
        val lengths =
            mapOf(
                Duration.parse("P3DT5H7M") to "3 days, 5 hr",
                Duration.parse("P3DT7M") to "3 days",
                Duration.parse("PT2H5M") to "2 hr, 5 min",
                Duration.ofHours(2) to "2 hr",
                Duration.parse("PT5M42S") to "5 min",
                Duration.ofSeconds(42) to "< 1 min",
            )

        assertEquals(lengths.values.toList(), lengths.keys.map { text.duration(it) })
        assertEquals("5 min, 42 sec", text.duration(Duration.parse("PT5M42S"), ChronoUnit.SECONDS))
        assertEquals("0 sec", text.duration(Duration.ZERO, ChronoUnit.SECONDS))
    }

    @Test
    fun `a chosen duration is in whole words`() {
        assertEquals("30 minutes", text.duration(Duration.ofMinutes(30), isShort = false))
        assertEquals("1 hour, 30 minutes", text.duration(Duration.ofMinutes(90), isShort = false))
        assertEquals("1 day", text.duration(Duration.ofDays(1), isShort = false))
    }

    @Test
    fun `a duration below ten seconds has the digits that a measured time needs`() {
        val lengths =
            mapOf(
                Duration.ZERO to "0\u00a0ms",
                Duration.ofNanos(40_000) to "0.04\u00a0ms",
                Duration.ofNanos(1_234_567) to "1.2\u00a0ms",
                Duration.ofMillis(3) to "3\u00a0ms",
                Duration.ofNanos(345_678_000) to "345\u00a0ms",
                Duration.ofMillis(1_234) to "1.2\u00a0sec",
                Duration.ofSeconds(2) to "2\u00a0sec",
                Duration.ofMillis(9_999) to "9.9\u00a0sec",
                Duration.ofMillis(15_400) to "15 sec",
                Duration.ofMinutes(90) to "1 hr, 30 min",
            )

        assertEquals(lengths.values.toList(), lengths.keys.map { text.duration(it, ChronoUnit.MILLIS) })
        assertEquals("5 min, 42 sec", text.duration(Duration.parse("PT5M42S"), ChronoUnit.MILLIS))
    }

    @Test
    @Config(qualifiers = "de")
    fun `a measured time has the decimal separator of the language`() {
        assertEquals("1,2\u00a0Sek.", text.duration(Duration.ofMillis(1_234), ChronoUnit.MILLIS))
    }

    private fun age(
        length: Duration,
        position: AgePosition = AgePosition.START,
        smallest: ChronoUnit = ChronoUnit.MINUTES,
    ) = text.age(time = NOW - length, now = NOW, position = position, smallest = smallest)

    private fun text(
        zone: ZoneId = ZoneOffset.UTC,
        is24Hour: Boolean = false,
    ) = TimeText(resources = RuntimeEnvironment.getApplication().resources, zone = zone, is24Hour = is24Hour)
}
