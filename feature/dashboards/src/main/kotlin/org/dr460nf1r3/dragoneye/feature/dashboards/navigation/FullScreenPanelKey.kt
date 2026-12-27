package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The [panel] is the value of a `PanelKey`. */
@Serializable
data class FullScreenPanelKey(
    val uid: String,
    val panel: String,
) : NavKey
