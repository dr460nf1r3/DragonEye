package org.dr460nf1r3.dragoneye.feature.alerts.navigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/** The detail of one alert. */
@Immutable
data class ShownAlert(
    val alert: Alert,
) : ScreenContent
