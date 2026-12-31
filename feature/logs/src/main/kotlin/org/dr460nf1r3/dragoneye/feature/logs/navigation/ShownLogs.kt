package org.dr460nf1r3.dragoneye.feature.logs.navigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/** The query in the editor of the logs. The lines can be from another one. */
@Immutable
data class ShownLogs(
    val expression: String,
    val window: TimeWindow,
) : ScreenContent
