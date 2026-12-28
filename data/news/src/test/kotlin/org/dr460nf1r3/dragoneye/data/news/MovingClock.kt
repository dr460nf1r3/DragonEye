package org.dr460nf1r3.dragoneye.data.news

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

internal class MovingClock : Clock() {
    var now: Instant = Instant.EPOCH

    override fun instant() = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId?) = this
}
