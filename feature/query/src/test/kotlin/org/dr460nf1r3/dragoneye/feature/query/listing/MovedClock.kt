package org.dr460nf1r3.dragoneye.feature.query.listing

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** The time at which Prometheus answers in the tests of the lists. */
internal val LISTED_AT: Instant = Instant.parse("2026-12-27T14:30:00Z")

internal fun listedBefore(seconds: Long): Instant = LISTED_AT - Duration.ofSeconds(seconds)

/** The test moves the time with [now]. */
internal class MovedClock(
    var now: Instant = LISTED_AT,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = now
}
