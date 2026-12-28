package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardCalendar
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import java.time.DayOfWeek
import java.time.Month
import java.time.ZoneId

/** Grafana counts the months from zero, and it has a word such as `browser` for the first day of the language. */
internal fun calendarOf(dashboard: JsonObject): DashboardCalendar {
    val month = dashboard.whole("fiscalYearStartMonth")
    val day = dashboard.text("weekStart")
    return DashboardCalendar(
        fiscalYearStart = Month.entries.find { it.ordinal == month } ?: Month.JANUARY,
        weekStart = DayOfWeek.entries.find { it.name.equals(day, ignoreCase = true) },
    )
}

internal fun zoneOf(name: String): DashboardZone {
    val id = if (name == "utc") "UTC" else name
    return if (id in ZoneId.getAvailableZoneIds()) DashboardZone.Fixed(id) else DashboardZone.Device
}
