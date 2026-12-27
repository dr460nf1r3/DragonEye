package org.dr460nf1r3.dragoneye.feature.alerts.action

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class NextAfterTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `an end before the time of now is tomorrow, also when the clock changes`() {
        val evening = Instant.parse("2026-03-28T20:00:00Z")

        assertEquals(Instant.parse("2026-03-28T21:30:00Z"), LocalTime.of(22, 30).nextAfter(evening, berlin))
        assertEquals(Instant.parse("2026-03-29T06:00:00Z"), LocalTime.of(8, 0).nextAfter(evening, berlin))
        assertEquals(Instant.parse("2026-03-29T19:00:00Z"), LocalTime.of(21, 0).nextAfter(evening, berlin))
    }
}
