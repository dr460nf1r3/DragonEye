package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey

@Immutable
internal data class Destinations(
    val all: List<TopLevelDestination>,
) {
    companion object {
        /** Settings are not here, because they open from the top bar. */
        val DEFAULT =
            Destinations(
                listOf(
                    TopLevelDestination(
                        key = DashboardListKey,
                        label = R.string.app_dashboards,
                        icon = R.drawable.app_dashboard,
                    ),
                    TopLevelDestination(
                        key = AlertListKey,
                        label = R.string.app_alerts,
                        icon = R.drawable.app_alert,
                    ),
                ),
            )
    }
}
