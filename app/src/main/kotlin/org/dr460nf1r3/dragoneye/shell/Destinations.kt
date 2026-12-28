package org.dr460nf1r3.dragoneye.shell

import androidx.compose.runtime.Immutable
import androidx.navigation3.runtime.NavKey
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
    /** The destinations that the profile cannot use. */
    val missing: Set<NavKey>
        get() = (ALL - all.toSet()).map { it.key }.toSet()

    companion object {
        private val LOGS =
            TopLevelDestination(
                key = LogsKey(),
                label = R.string.app_logs,
                icon = Icons.drawable.ui_log,
            )

        // The other screens open from these ones. The settings are thus in their top bars.
        private val ALL =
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
                LOGS,
            )

        /** The logs need a Loki data source. */
        fun forProfile(hasLogs: Boolean) = Destinations(if (hasLogs) ALL else ALL - LOGS)
    }
}
