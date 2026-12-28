package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** The time and the zone of the phone. The user can travel while a dashboard is open, so each state asks again. */
internal class PhoneTime
    @Inject
    constructor(
        private val clock: Clock,
        private val device: DeviceZone,
    ) {
        fun now(): Instant = clock.instant()

        fun zone(): ZoneId = device.current()
    }
