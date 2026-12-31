package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart

@Serializable
data class DashboardKey(
    val uid: String,
    /** What the link that leads here says about the time and the variables. */
    val start: DashboardStart = DashboardStart(),
    val origin: DashboardOrigin = DashboardOrigin.STARRED,
) : NavKey
