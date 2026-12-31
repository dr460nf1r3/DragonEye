package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/**
 * The list of the navigation bar, or with [matchers] as its first filter the list of a link. A link is always about the
 * active profile, and its list has a way back.
 */
@Serializable
data class AlertListKey(
    val matchers: List<LabelMatcher> = emptyList(),
) : NavKey {
    /** Only this list can show all profiles. */
    val isOfNavigationBar: Boolean get() = matchers.isEmpty()
}
