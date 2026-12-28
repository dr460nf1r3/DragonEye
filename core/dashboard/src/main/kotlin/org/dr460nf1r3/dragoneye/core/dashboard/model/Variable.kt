package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** A template variable. The name is the text after the dollar sign. */
@Serializable
public sealed interface Variable {
    public val name: String
    public val label: String?
    public val isHidden: Boolean

    /** The value that the dashboard was saved with. */
    public val saved: VariableValue?
    public val traits: VariableTraits

    /** The options are the answer to a query, for example `label_values(up, job)`. */
    @Serializable
    public data class Query(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val sourceUid: String,
        val query: String,
        val regex: String?,
        val sort: Sort,
        val hasTimeRefresh: Boolean,
        val choice: Choice,
        /** The other parts of a query that is not only a text, by their names in the plugin of the data source. */
        val queryFields: Map<String, String> = emptyMap(),
        /** True if the [regex] reads the text of an option and not its value. */
        val isTextFiltered: Boolean = false,
        val fixed: FixedOptions? = null,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    @Serializable
    public data class Custom(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val options: List<VariableOption>,
        val choice: Choice,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    @Serializable
    public data class Constant(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    @Serializable
    public data class Interval(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val options: List<VariableOption>,
        /** Null if the user cannot select the automatic interval. */
        val automatic: Automatic? = null,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable {
        /** Divides the time range into [steps] intervals. An interval is not shorter than [minimum]. */
        @Serializable
        public data class Automatic(
            val steps: Int,
            val minimum: String,
        )
    }

    /** The user types the value. */
    @Serializable
    public data class Textbox(
        override val name: String,
        override val label: String?,
        override val saved: VariableValue?,
        override val isHidden: Boolean,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    /** The options are the data sources of one type. */
    @Serializable
    public data class DataSource(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val sourceType: String,
        val regex: String?,
        val choice: Choice,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    /** Has one of two values, and nothing else. */
    @Serializable
    public data class Switch(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val onValue: String,
        val offValue: String,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    /** The user filters and groups all queries of one data source. The value is a [VariableValue.Filtered]. */
    @Serializable
    public data class Filters(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val sourceUid: String,
        /** They also count, but the user does not see them. */
        val base: List<LabelFilter> = emptyList(),
        /** The labels that the user can select. Null means the labels that the queries of the dashboard have. */
        val labels: List<String>? = null,
        val hasGroups: Boolean = false,
        /** The name that an old link has for the groups, from the time when they were a variable of their own. */
        val oldGroupName: String? = null,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    @Serializable
    public data class Unsupported(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val typeName: String,
        override val traits: VariableTraits = VariableTraits(),
    ) : Variable

    /** [allValue] replaces the list of all options when the user selects "All". */
    @Serializable
    public data class Choice(
        val isMulti: Boolean,
        val hasAll: Boolean,
        val allValue: String?,
    )

    /** Options that the dashboard adds to the ones of the query. */
    @Serializable
    public data class FixedOptions(
        val options: List<VariableOption>,
        val place: Place,
    ) {
        public enum class Place { BEFORE, AFTER, SORTED }
    }

    @Serializable
    public data class Sort(
        val order: Order,
        val isDescending: Boolean,
    ) {
        public enum class Order { NONE, ALPHABETICAL, NUMERICAL, ALPHABETICAL_IGNORE_CASE, NATURAL }
    }
}
