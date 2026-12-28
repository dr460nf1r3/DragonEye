package org.dr460nf1r3.dragoneye.relay

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** Stands at [NOW] until a test sets another [time]. */
internal class SettableClock(
    var time: Instant = NOW,
) : Clock() {
    override fun getZone(): ZoneId = CLOCK.zone

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = time
}
