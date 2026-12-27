package org.dr460nf1r3.dragoneye.core.dashboard.model

import java.time.Instant

public data class SnapshotSummary(
    /** The UID of the dashboard. */
    val uid: String,
    val title: String,
    val takenAt: Instant,
)
