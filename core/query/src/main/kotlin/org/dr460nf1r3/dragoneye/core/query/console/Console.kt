package org.dr460nf1r3.dragoneye.core.query.console

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.LokiOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage

/**
 * Runs a query as a dashboard with one panel. The step, the macros, the legend and the drawing are thus the same as on
 * a dashboard.
 */
public class Console(
    private val viewer: DashboardViewer,
) {
    /** The panel that draws the result of the [query]. */
    public fun panel(
        profile: Profile,
        query: ConsoleQuery,
    ): Panel =
        Panel(
            key = key,
            title = "",
            description = null,
            grid = GridPosition(x = 0, y = 0, width = 24, height = 8),
            targets = listOf(target(profile, query)),
            query = QueryOptions(maxDataPoints = null, minInterval = null, relativeTime = null, timeShift = null),
            fields = FieldRules(FieldOptions(), overrides = emptyList()),
            repeat = null,
            scope = VariableSelection(),
            transformations = emptyList(),
            content =
                when (query.mode) {
                    ConsoleQuery.Mode.TABLE -> PanelContent.Table(hasHeader = true, sort = emptyList())
                    ConsoleQuery.Mode.GRAPH -> PanelContent.TimeSeries(legend)
                },
        )

    /** The result for a panel that is [width] pixels wide. The flow ends after the result or the error. */
    public fun run(
        profile: Profile,
        query: ConsoleQuery,
        width: Int,
    ): Flow<PanelState> {
        val row = Row(title = null, isCollapsed = false, repeat = null, panels = listOf(panel(profile, query)))
        val dashboard =
            Dashboard(
                uid = "",
                title = "",
                window = query.window,
                refresh = null,
                timeZone = DashboardZone.Device,
                variables = emptyList(),
                rows = listOf(row),
                isStarred = false,
            )
        val resolved = ResolvedDashboard(dashboard, variables = emptyList(), rows = dashboard.rows)
        val view =
            DashboardView(
                profile = profile,
                resolved = resolved,
                window = query.window,
                refresh = null,
                widths = mapOf(key to width),
            )
        return viewer.panels(view).map { it[key] ?: PanelState.Loading }
    }

    private fun target(
        profile: Profile,
        query: ConsoleQuery,
    ): Target {
        val isTable = query.mode == ConsoleQuery.Mode.TABLE
        return Target(
            refId = "A",
            sourceUid = query.sourceIn(profile).orEmpty(),
            expression = query.expression,
            legend = AUTOMATIC_LEGEND,
            isInstant = isTable,
            isRange = !isTable,
            format = if (isTable) "table" else "time_series",
            minStep = null,
            model = JsonObject(mapOf("expr" to JsonPrimitive(query.expression))),
            loki = if (query.language == QueryLanguage.LOGQL) LokiOptions(MAX_LINES) else null,
        )
    }

    private companion object {
        /** Grafana writes this instead of a name when it chooses the names of the series. */
        const val AUTOMATIC_LEGEND = "__auto"

        /** The default of Grafana. An answer with numbers does not use it. */
        const val MAX_LINES = 1_000
        val key = PanelKey("console")
        val legend = LegendOptions(isVisible = true, isTable = false, calculations = emptyList())
    }
}
