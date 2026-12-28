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
    ) : Variable

    @Serializable
    public data class Custom(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val options: List<VariableOption>,
        val choice: Choice,
    ) : Variable

    @Serializable
    public data class Constant(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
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
        override val isHidden: Boolean,
        override val saved: VariableValue?,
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
    ) : Variable

    @Serializable
    public data class Unsupported(
        override val name: String,
        override val label: String?,
        override val isHidden: Boolean,
        override val saved: VariableValue?,
        val typeName: String,
    ) : Variable

    /** [allValue] replaces the list of all options when the user selects "All". */
    @Serializable
    public data class Choice(
        val isMulti: Boolean,
        val hasAll: Boolean,
        val allValue: String?,
    )

    @Serializable
    public data class Sort(
        val order: Order,
        val isDescending: Boolean,
    ) {
        public enum class Order { NONE, ALPHABETICAL, NUMERICAL, ALPHABETICAL_IGNORE_CASE, NATURAL }
    }
}
