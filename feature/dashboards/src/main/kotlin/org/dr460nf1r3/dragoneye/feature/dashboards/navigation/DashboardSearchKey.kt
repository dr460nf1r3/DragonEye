package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The list of the dashboards above another screen, with the [text] in its search. */
@Serializable
data class DashboardSearchKey(
    val text: String,
) : NavKey
