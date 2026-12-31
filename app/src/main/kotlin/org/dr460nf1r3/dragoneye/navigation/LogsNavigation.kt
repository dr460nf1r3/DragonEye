package org.dr460nf1r3.dragoneye.navigation

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelLogs
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.logs.related.logMatchers
import org.dr460nf1r3.dragoneye.core.logs.related.logPeriod
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.promql.labelMatchersIn
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks
import org.dr460nf1r3.dragoneye.feature.logs.navigation.RelatedSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.SurroundingKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.feature.query.navigation.QueryLogKey

internal fun Navigator.logsLinks(common: CommonLinks): LogsLinks =
    LogsLinks(
        common = common,
        onOpenLog = { open(QueryLogKey) },
        onOpenProfile = common.onSignIn,
        onOpenNumbers = ::openAsGraph,
        onShowSurrounding = ::showSurrounding,
        onOpenLogs = { search -> open(LogsKey(search)) },
    )

internal fun Navigator.showSurrounding(place: LinePlace) = open(SurroundingKey(place))

internal fun Navigator.openLogs(expression: String) = open(LogsKey(LogSearch(expression)))

/** The console cannot show the lines of the [query]. */
internal fun Navigator.openLogs(query: ConsoleQuery) =
    open(LogsKey(LogSearch(query.expression, query.window, query.source)))

private fun Navigator.openAsGraph(search: LogSearch) =
    open(
        ConsoleKey(
            ConsoleQuery(
                expression = search.expression,
                mode = ConsoleQuery.Mode.GRAPH,
                window = search.window,
                language = QueryLanguage.LOGQL,
                source = search.source,
            ),
        ),
    )

internal fun Navigator.showLogs(alert: Alert) =
    open(LogsKey(RelatedSearch(alert.logMatchers(), alert.logPeriod.toWindow())))

internal fun Navigator.openLogs(panel: PanelLogs) =
    open(
        LogsKey(
            when (panel) {
                is PanelLogs.Lines -> {
                    LogSearch(
                        expression = panel.expression,
                        window = panel.window,
                        source = panel.source,
                    )
                }

                is PanelLogs.Related -> {
                    RelatedSearch(labelMatchersIn(panel.promql), panel.window)
                }
            },
        ),
    )
