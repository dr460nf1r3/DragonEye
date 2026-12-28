package org.dr460nf1r3.dragoneye.testing.fakes

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** A clock that stands still until a test moves it. */
class FakeClock(
    private var now: Instant,
) : Clock() {
    fun pass(duration: Duration) {
        now += duration
    }

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = error("The clock of a test has one zone")
}
