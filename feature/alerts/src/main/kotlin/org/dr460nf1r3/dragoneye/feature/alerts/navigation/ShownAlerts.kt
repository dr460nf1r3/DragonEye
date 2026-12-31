package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/** The list of the alerts. */
@Immutable
data class ShownAlerts(
    /** The active alerts that pass the [filter]. The list can also show others, for example silenced ones. */
    val active: Int,
    val filter: AlertFilter,
) : ScreenContent
