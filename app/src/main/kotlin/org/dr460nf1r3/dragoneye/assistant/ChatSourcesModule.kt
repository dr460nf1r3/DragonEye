package org.dr460nf1r3.dragoneye.assistant

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.alerts.AlertHistory
import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.assistant.read.StackSources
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

/** What the assistant reads. */
@Module
@InstallIn(SingletonComponent::class)
internal object ChatSourcesModule {
    @Provides
    fun alerts(
        source: AlertSource,
        history: AlertHistory,
        silences: SilenceControl,
    ): StackSources.Alerts = StackSources.Alerts(source = source, history = history, silences = silences)

    @Provides
    fun queries(
        console: Console,
        metrics: PromqlCatalog,
        logs: LogSource,
        rules: RuleSource,
        targets: TargetSource,
    ): StackSources.Queries =
        StackSources.Queries(console = console, metrics = metrics, logs = logs, rules = rules, targets = targets)

    @Provides
    fun dashboards(
        catalog: DashboardCatalog,
        panels: PanelReader,
        annotations: AnnotationSource,
        freeQueries: FreeQueries,
    ): StackSources.Dashboards =
        StackSources.Dashboards(
            catalog = catalog,
            panels = panels,
            annotations = annotations,
            freeQueries = freeQueries,
        )

    @Provides
    fun sources(
        alerts: StackSources.Alerts,
        queries: StackSources.Queries,
        dashboards: StackSources.Dashboards,
        health: StackHealthSource,
    ): StackSources = StackSources(alerts = alerts, queries = queries, dashboards = dashboards, health = health)
}
