package org.dr460nf1r3.dragoneye.feature.query.target

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** The test moves the time with [now]. */
internal class MovedClock(
    var now: Instant = LISTED_AT,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = now
}
