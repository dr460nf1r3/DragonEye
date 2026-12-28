package org.dr460nf1r3.dragoneye.core.auth

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.toJavaDuration

internal class MovableClock : Clock() {
    private var time = Instant.parse("2026-12-27T10:00:00Z")

    fun advance(by: Duration) {
        time += by.toJavaDuration()
    }

    override fun instant(): Instant = time

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
