package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/**
 * The list of the navigation bar, or with a [filter] as its first one the list of a link. A link is always about the
 * active profile, and its list has a way back.
 */
@Serializable
data class AlertListKey(
    val filter: AlertFilter = AlertFilter(),
) : NavKey {
    /** Only this list can show all profiles. */
    val isOfNavigationBar: Boolean get() = filter == AlertFilter()

    constructor(matchers: List<LabelMatcher>) : this(AlertFilter(matchers = matchers))
}
