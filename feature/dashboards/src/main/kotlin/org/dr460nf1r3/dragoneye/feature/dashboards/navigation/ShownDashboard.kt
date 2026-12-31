package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/** A dashboard with the choices of the user. */
@Immutable
data class ShownDashboard(
    val uid: String,
    val title: String,
    val window: TimeWindow,
    /** By the name of the variable, without the ones that the dashboard hides. */
    val values: Map<String, String>,
) : ScreenContent
