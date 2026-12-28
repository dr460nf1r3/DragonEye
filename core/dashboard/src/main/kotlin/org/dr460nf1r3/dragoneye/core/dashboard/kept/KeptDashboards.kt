package org.dr460nf1r3.dragoneye.core.dashboard.kept

import kotlinx.serialization.builtins.ListSerializer
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.kept.KeptKind

/** A starred dashboard with its results. The ID is its UID. */
public val KEPT_DASHBOARD: KeptKind<DashboardSnapshot> =
    KeptKind(
        name = "dashboard",
        version = 1,
        serializer = DashboardSnapshot.serializer(),
        isEvictable = true,
        trim = DashboardSnapshot::withoutTooLarge,
    )

/** All dashboards of the profile, with the ID [DASHBOARD_LIST]. */
public val KEPT_DASHBOARD_LIST: KeptKind<List<DashboardSummary>> =
    KeptKind(name = "dashboards", version = 1, serializer = ListSerializer(DashboardSummary.serializer()))

public const val DASHBOARD_LIST: String = "all"
