package org.dr460nf1r3.dragoneye.feature.logs.navigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

/** What another screen wants to see in the logs. */
@Serializable
sealed interface LogLink {
    val window: TimeWindow
}
