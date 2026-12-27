package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlin.time.Duration

@Serializable
public data class Dashboard(
    val uid: String,
    val title: String,
    val window: TimeWindow,
    val refresh: Duration?,
    val timeZone: DashboardZone,
    val variables: List<Variable>,
    val rows: List<Row>,
    val isStarred: Boolean,
    val links: List<DashboardLink> = emptyList(),
)
