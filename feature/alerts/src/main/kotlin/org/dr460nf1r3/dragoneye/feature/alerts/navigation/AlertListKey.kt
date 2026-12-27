package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** The alerts of the active profile. The [matchers] are the first filter, and a list that has some has a way back. */
@Serializable
data class AlertListKey(
    val matchers: List<LabelMatcher> = emptyList(),
) : NavKey
