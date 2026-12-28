package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Immutable
internal data class Destinations(
    val all: List<TopLevelDestination>,
) {
    companion object {
        /** The other screens open from these ones. The settings are thus in their top bars. */
        val DEFAULT =
            Destinations(
                listOf(
                    TopLevelDestination(
                        key = DashboardListKey,
                        label = R.string.app_dashboards,
                        icon = Icons.drawable.ui_dashboard,
                    ),
                    TopLevelDestination(
                        key = AlertListKey(),
                        label = R.string.app_alerts,
                        icon = Icons.drawable.ui_alert,
                    ),
                    TopLevelDestination(
                        key = ConsoleKey(),
                        label = R.string.app_query,
                        icon = Icons.drawable.ui_query,
                    ),
                    TopLevelDestination(
                        key = LogsKey(),
                        label = R.string.app_logs,
                        icon = Icons.drawable.ui_log,
                    ),
                ),
            )
    }
}
