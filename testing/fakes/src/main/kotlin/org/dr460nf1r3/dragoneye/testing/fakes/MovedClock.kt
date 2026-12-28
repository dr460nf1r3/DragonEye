package org.dr460nf1r3.dragoneye.testing.fakes

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** The test moves the time with [now]. */
class MovedClock(
    var now: Instant = Instant.parse("2026-12-27T14:30:00Z"),
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = now
}
