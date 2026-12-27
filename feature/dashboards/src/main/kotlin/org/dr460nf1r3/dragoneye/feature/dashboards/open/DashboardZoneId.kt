package org.dr460nf1r3.dragoneye.feature.dashboards.open

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import java.time.DateTimeException
import java.time.ZoneId

/** The zone for all times on the screen. A zone that this phone does not know gives the zone of the phone. */
internal fun DashboardZone.toZoneId(): ZoneId =
    when (this) {
        DashboardZone.Device -> ZoneId.systemDefault()
        is DashboardZone.Fixed -> knownZone(zoneId) ?: ZoneId.systemDefault()
    }

private fun knownZone(id: String): ZoneId? =
    try {
        ZoneId.of(id)
    } catch (_: DateTimeException) {
        null
    }
