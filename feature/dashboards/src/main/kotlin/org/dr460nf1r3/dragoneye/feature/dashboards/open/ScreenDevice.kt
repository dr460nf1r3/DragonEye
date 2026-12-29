package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.model.DeviceNetwork
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import javax.inject.Inject

private val RECENT = Duration.ofHours(6)

/** The time and the network of the device, which can both change while a dashboard is open. */
internal class ScreenDevice
    @Inject
    constructor(
        private val clock: Clock,
        private val zone: DeviceZone,
        val network: DeviceNetwork,
    ) {
        /** The user can travel while the dashboard is open, so each state asks for it again. */
        fun zone(): ZoneId = zone.current()

        fun recentPeriod(): TimeRange = clock.instant().let { now -> TimeRange(start = now - RECENT, end = now) }
    }
