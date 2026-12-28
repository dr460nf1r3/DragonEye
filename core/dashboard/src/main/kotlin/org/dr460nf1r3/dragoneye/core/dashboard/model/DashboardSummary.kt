package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class DashboardSummary(
    val uid: String,
    val title: String,
    val folder: String?,
    val tags: List<String>,
    val isStarred: Boolean,
)
