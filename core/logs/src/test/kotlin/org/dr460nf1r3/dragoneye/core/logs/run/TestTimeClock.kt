package org.dr460nf1r3.dragoneye.core.logs.run

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** Has the virtual time of a test, so a waiting time and a time of the clock pass together. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TestTimeClock(
    private val scheduler: TestCoroutineScheduler,
    private val start: Instant,
) : Clock() {
    override fun instant(): Instant = start.plusMillis(scheduler.currentTime)

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
