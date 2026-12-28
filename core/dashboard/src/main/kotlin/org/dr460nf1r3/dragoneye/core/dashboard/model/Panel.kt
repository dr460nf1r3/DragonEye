package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class Panel(
    val key: PanelKey,
    val title: String,
    val description: String?,
    val grid: GridPosition,
    val targets: List<Target>,
    val query: QueryOptions,
    val fields: FieldRules,
    /** The variable that gives one copy of the panel for each of its values. */
    val repeat: String?,
    /** The values that a repeat fixes for this copy. They win over the values of the dashboard. */
    val scope: VariableSelection,
    /** True if Grafana changes the result before it draws it, which the app does not do. */
    val hasTransformations: Boolean,
    val content: PanelContent,
    val repeatLayout: RepeatLayout = RepeatLayout(),
    /** Null means the time zone of the dashboard. */
    val timeZone: DashboardZone? = null,
    /** The row or the tab that has the variables of the panel. */
    val section: SectionKey? = null,
    val conditions: Conditions? = null,
    val links: List<DataLink> = emptyList(),
) {
    /**
     * The targets that Grafana gets. The app does not know the queries of other data sources and only sends them if an
     * expression can need their result.
     */
    val sentTargets: List<Target>
        get() = if (targets.any { it.isServerExpression }) targets else targets.filter { it.expression.isNotBlank() }
}
