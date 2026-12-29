package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.toZoneId
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneOf
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Gives the periods of a dashboard at the current time. */
internal class DashboardPeriods
    @Inject
    constructor(
        private val clock: Clock,
        private val device: DeviceZone,
        private val elapsed: TimeSource,
    ) {
        fun now(): Instant = clock.instant()

        /** For the question how long ago something was. The user can change the clock of the phone, but not this. */
        fun mark(): TimeMark = elapsed.markNow()

        fun periodOf(dashboard: Dashboard): QueryPeriod =
            QueryPeriod(now(), dashboard.timeZone.toZoneId(device.current()), dashboard.calendar)

        fun zoneOf(
            dashboard: Dashboard,
            panel: Panel,
        ): ZoneId = dashboard.zoneOf(panel).toZoneId(device.current())
    }
