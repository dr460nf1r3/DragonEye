package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** It has no title, because the list of all dashboards has the current one. */
@Serializable
public data class RecentDashboard(
    val uid: String,
    @Serializable(InstantSerializer::class) val openedAt: Instant,
)
