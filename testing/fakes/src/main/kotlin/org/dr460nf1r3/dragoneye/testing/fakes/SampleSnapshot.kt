package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Duration
import java.time.Instant

val SNAPSHOT_TIME: Instant = Instant.parse("2026-12-27T10:00:00Z")

/** A starred dashboard without panels. */
fun snapshot(
    uid: String,
    title: String,
): DashboardSnapshot {
    val dashboard =
        Dashboard(
            uid = uid,
            title = title,
            window = TimeWindow(from = "now-1h", to = "now"),
            refresh = null,
            timeZone = DashboardZone.Device,
            variables = emptyList(),
            rows = emptyList(),
            isStarred = true,
        )
    return DashboardSnapshot(
        takenAt = SNAPSHOT_TIME,
        resolved = ResolvedDashboard(dashboard, variables = emptyList(), rows = emptyList()),
        window = dashboard.window,
        range = TimeRange(start = SNAPSHOT_TIME - Duration.ofHours(1), end = SNAPSHOT_TIME),
        panels = emptyMap(),
    )
}
