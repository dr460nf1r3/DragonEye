package org.dr460nf1r3.dragoneye.core.dashboard.model

import java.time.DateTimeException
import java.time.ZoneId

/** A zone that this phone does not know must not hide the data, so the zone of the [device] replaces it. */
public fun DashboardZone.toZoneId(device: ZoneId): ZoneId =
    when (this) {
        DashboardZone.Device -> device
        is DashboardZone.Fixed -> knownZone(zoneId) ?: device
    }

/** The zone that Grafana calls [name], or null if this phone does not know it. */
public fun zoneNamed(name: String): DashboardZone? =
    when (name) {
        "browser" -> DashboardZone.Device
        "utc" -> DashboardZone.Fixed("UTC")
        in ZoneId.getAvailableZoneIds() -> DashboardZone.Fixed(name)
        else -> null
    }

/** The panel can have its own zone, which wins over the zone of its dashboard. */
public fun Dashboard.zoneOf(panel: Panel): DashboardZone = panel.timeZone ?: timeZone

private fun knownZone(id: String): ZoneId? =
    try {
        ZoneId.of(id)
    } catch (_: DateTimeException) {
        null
    }
