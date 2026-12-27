package org.dr460nf1r3.dragoneye.feature.alerts.action

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** The next moment with this time on the clock of the user, today or tomorrow. */
internal fun LocalTime.nextAfter(
    now: Instant,
    zone: ZoneId,
): Instant {
    val today = now.atZone(zone).with(this).toInstant()
    return if (today > now) {
        today
    } else {
        now
            .atZone(zone)
            .plusDays(1)
            .with(this)
            .toInstant()
    }
}
