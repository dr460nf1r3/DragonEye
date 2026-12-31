package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.AlertFilter
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

/** The screen of the app that shows what a tool read. Each query is as the model wrote it and as the app sent it. */
@Serializable
public sealed interface StepTarget {
    @Serializable
    public data class Alerts(
        val filter: AlertFilter = AlertFilter(),
    ) : StepTarget

    @Serializable
    public data class History(
        val matchers: List<LabelMatcher>,
        val window: TimeWindow,
    ) : StepTarget

    @Serializable
    public data object Silences : StepTarget

    @Serializable
    public data class Console(
        val query: ConsoleQuery,
    ) : StepTarget

    @Serializable
    public data class Logs(
        val expression: String,
        val window: TimeWindow,
    ) : StepTarget

    @Serializable
    public data class Rules(
        val search: String,
    ) : StepTarget

    @Serializable
    public data class Targets(
        val search: String,
    ) : StepTarget

    @Serializable
    public data object Health : StepTarget

    @Serializable
    public data class Dashboards(
        val search: String,
    ) : StepTarget

    /** Without a [panel], it is the dashboard as a whole. */
    @Serializable
    public data class Dashboard(
        val uid: String,
        val panel: PanelKey? = null,
        val window: TimeWindow? = null,
        val selection: VariableSelection = VariableSelection(),
    ) : StepTarget
}
