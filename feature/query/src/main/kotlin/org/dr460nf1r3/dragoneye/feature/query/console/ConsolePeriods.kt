package org.dr460nf1r3.dragoneye.feature.query.console

import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.time.rangeAt
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

private val RECENT = Duration.ofHours(1)

/** The period of a query at the current time. A link can have a window that is not valid. */
internal class ConsolePeriods
    @Inject
    constructor(
        private val clock: Clock,
        private val device: DeviceZone,
    ) {
        fun rangeOf(window: TimeWindow): TimeRange {
            val now = clock.instant()
            return window.rangeAt(now, device.current()) ?: TimeRange(start = now - RECENT, end = now)
        }
    }
