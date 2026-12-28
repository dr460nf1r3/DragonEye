package org.dr460nf1r3.dragoneye.feature.logs.navigation

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow

/** The query that a link opens. */
@Serializable
data class LogSearch(
    /** LogQL that gives lines. */
    val expression: String,
    override val window: TimeWindow = LAST_HOUR,
    /** The UID of another Loki data source than the one of the profile, for example of a panel. */
    val source: String? = null,
) : LogLink {
    companion object {
        val LAST_HOUR: TimeWindow = TimeWindow(from = "now-1h", to = "now")
    }
}
