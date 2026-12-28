package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.TimeRange

/**
 * What the variables of a dashboard need from one type of data source. The app has one implementation for each type, in
 * a map with the ID of the plugin as its key, for example `prometheus`.
 */
public interface SourceVariables {
    /** True if the server groups a query by the labels in `groupByKeys`. */
    public val hasGroups: Boolean

    /** The operators of a filter, in the order in which the user sees them. */
    public val operators: List<LabelFilter.Operator>

    /** The options in the order of the answer, before the regular expression of the variable. */
    public suspend fun options(
        profile: Profile,
        query: Query,
    ): Outcome<List<VariableOption>>

    /** The labels that a filter of the queries in the [scope] can have. */
    public suspend fun labels(
        profile: Profile,
        scope: Scope,
    ): Outcome<List<String>>

    /** The values that the [label] has in the queries of the [scope]. */
    public suspend fun values(
        profile: Profile,
        label: String,
        scope: Scope,
    ): Outcome<List<String>>

    /** The [expression] with all [filters], or null if the app cannot read it. The filters are complete. */
    public fun filtered(
        expression: String,
        filters: List<LabelFilter>,
    ): String?

    /** False if no query of this type can have the [filter], for example because of its operator. */
    public fun canHave(filter: LabelFilter): Boolean

    /** The [filters] as the text that a query has in place of the variable. A query can have each of them. */
    public fun textOf(filters: List<LabelFilter>): String

    /** A query of a variable without open references. The [source] is the UID of the data source. */
    public data class Query(
        val source: String,
        val text: String,
        /** The other parts of the query, by their names in the plugin. */
        val fields: Map<String, String>,
        val range: TimeRange,
    )

    /** The queries that a filter changes, and the other [filters] on them. */
    public data class Scope(
        val source: String,
        val expressions: List<String>,
        val filters: List<LabelFilter>,
        val range: TimeRange,
    )
}
