package org.dr460nf1r3.dragoneye.assistant

import org.dr460nf1r3.dragoneye.core.assistant.prompt.ScreenContext
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.ShownAlert
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.ShownAlerts
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownDashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.ShownPanel
import org.dr460nf1r3.dragoneye.feature.logs.navigation.ShownLogs
import org.dr460nf1r3.dragoneye.feature.query.navigation.ShownQuery
import org.dr460nf1r3.dragoneye.feature.silences.navigation.ShownSilences

/** What the assistant gets of the screen. A screen without a content of these types has nothing for it. */
internal fun ScreenContent?.toContext(): ScreenContext =
    when (this) {
        is ShownAlerts -> ScreenContext.Alerts(active = active, filter = filter)
        is ShownAlert -> ScreenContext.OneAlert(alert)
        is ShownDashboard -> toContext()
        is ShownPanel -> ScreenContext.Panel(dashboard = dashboard.toContext(), key = key, title = title)
        is ShownQuery -> ScreenContext.Query(query)
        is ShownLogs -> ScreenContext.Logs(expression = expression, window = window)
        is ShownSilences -> ScreenContext.Silences(active)
        else -> ScreenContext.Nothing
    }

private fun ShownDashboard.toContext() =
    ScreenContext.OneDashboard(uid = uid, title = title, window = window, values = values)
