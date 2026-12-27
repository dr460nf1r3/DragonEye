package org.dr460nf1r3.dragoneye.feature.dashboards.list

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.feature.dashboards.open.SnapshotAge

@Immutable
internal data class KeptDashboard(
    val uid: String,
    val title: String,
    val age: SnapshotAge,
)
