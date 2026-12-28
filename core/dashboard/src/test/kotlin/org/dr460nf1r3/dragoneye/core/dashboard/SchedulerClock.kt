package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
internal class SchedulerClock(
    private val test: TestScope,
) : Clock() {
    /** The user or the network can set the clock of a phone. */
    var offset: Duration = Duration.ZERO

    override fun instant(): Instant = START.plusMillis(test.testScheduler.currentTime) + offset

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = error("The engine must not change the zone of the phone")
}
