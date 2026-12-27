package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
internal class SchedulerClock(
    private val test: TestScope,
) : Clock() {
    override fun instant(): Instant = START.plusMillis(test.testScheduler.currentTime)

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = error("The engine must not change the zone of the phone")
}
