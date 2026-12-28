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
    /** How the result changes before the panel draws it, in this order. */
    val transformations: List<Transformation> = emptyList(),
    val content: PanelContent,
    val repeatLayout: RepeatLayout = RepeatLayout(),
    /** Null means the time zone of the dashboard. */
    val timeZone: DashboardZone? = null,
    /** The row or the tab that has the variables of the panel. */
    val section: SectionKey? = null,
    val conditions: Conditions? = null,
    val links: List<DataLink> = emptyList(),
    /** The ID in Grafana, which all copies of a repeated panel share. Null if the panel is not from Grafana. */
    val id: Long? = null,
) {
    /** Empty for a type that shows no result, for example a text, although a dashboard can have old queries for it. */
    val sentTargets: List<Target> get() = if (content.hasResult) targets else emptyList()

    /** True if the panel shows something that a server gives, which is the result of a query or a list. */
    val isRead: Boolean
        get() = sentTargets.isNotEmpty() || content.isList
}

/** Rows that no query gives. The app does not read anything for a type that it does not show. */
public val PanelContent.isList: Boolean
    get() = this is PanelContent.Listing && this !is PanelContent.Tile && !hasResult
