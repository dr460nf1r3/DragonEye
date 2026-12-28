package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import javax.inject.Inject

private val RECENT = Duration.ofHours(6)

internal class DeviceTime
    @Inject
    constructor(
        private val clock: Clock,
        private val device: DeviceZone,
    ) {
        /** The user can travel while the dashboard is open, so each state asks for it again. */
        fun zone(): ZoneId = device.current()

        fun recentPeriod(): TimeRange = clock.instant().let { now -> TimeRange(start = now - RECENT, end = now) }
    }
