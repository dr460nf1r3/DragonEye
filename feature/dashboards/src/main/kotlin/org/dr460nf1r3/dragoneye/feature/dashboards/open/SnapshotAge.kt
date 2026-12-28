package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.compose.runtime.Immutable
import java.time.Instant

@Immutable
internal data class SnapshotAge(
    val takenAt: Instant,
    val now: Instant,
)
