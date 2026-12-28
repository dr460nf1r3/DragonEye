package org.dr460nf1r3.dragoneye.core.dashboard.model

import java.time.DateTimeException
import java.time.ZoneId

/** A zone that this phone does not know must not hide the data, so the zone of the [device] replaces it. */
public fun DashboardZone.toZoneId(device: ZoneId): ZoneId =
    when (this) {
        DashboardZone.Device -> device
        is DashboardZone.Fixed -> knownZone(zoneId) ?: device
    }

/** The panel can have its own zone, which wins over the zone of its dashboard. */
public fun Dashboard.zoneOf(panel: Panel): DashboardZone = panel.timeZone ?: timeZone

private fun knownZone(id: String): ZoneId? =
    try {
        ZoneId.of(id)
    } catch (_: DateTimeException) {
        null
    }
