package org.dr460nf1r3.dragoneye.core.assistant.read

import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationSource
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.FreeQueries
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.health.StackHealthSource
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.query.PromqlCatalog
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.rule.RuleSource
import org.dr460nf1r3.dragoneye.core.query.target.TargetSource

/** What the tools read, with the login of the profile. These are the contracts of the screens. */
public data class StackSources(
    val alerts: Alerts,
    val queries: Queries,
    val dashboards: Dashboards,
    val health: StackHealthSource,
) {
    public data class Alerts(
        val source: AlertSource,
        val history: AlertHistory,
        /** The tools only read from it. */
        val silences: SilenceControl,
    )

    public data class Queries(
        val console: Console,
        val metrics: PromqlCatalog,
        val logs: LogSource,
        val rules: RuleSource,
        val targets: TargetSource,
    )

    public data class Dashboards(
        val catalog: DashboardCatalog,
        val panels: PanelReader,
        val annotations: AnnotationSource,
        val freeQueries: FreeQueries,
    )
}
