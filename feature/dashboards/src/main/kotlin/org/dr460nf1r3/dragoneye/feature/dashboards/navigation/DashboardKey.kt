package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class DashboardKey(
    val uid: String,
) : NavKey
