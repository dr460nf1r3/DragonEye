package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The options of all fields, and then the overrides in their order. A later override wins. */
@Serializable
public data class FieldRules(
    val defaults: FieldOptions,
    val overrides: List<Override>,
) {
    @Serializable
    public data class Override(
        val matcher: Matcher,
        val options: FieldOptions,
    )

    @Serializable
    public sealed interface Matcher {
        @Serializable
        public data class ByName(
            val name: String,
        ) : Matcher

        @Serializable
        public data class ByRegexp(
            val pattern: String,
        ) : Matcher

        @Serializable
        public data class ByType(
            val column: ColumnType,
        ) : Matcher

        /** With [isExcluding], it finds each field that has none of the [names]. */
        @Serializable
        public data class ByNames(
            val names: Set<String>,
            val isExcluding: Boolean = false,
        ) : Matcher

        @Serializable
        public data class ByTypes(
            val columns: Set<ColumnType>,
        ) : Matcher

        @Serializable
        public data class ByFrameRefId(
            val refId: String,
        ) : Matcher

        /** Compares the result of the [calculation] with the [value]. A result of yes or no needs no comparison. */
        @Serializable
        public data class ByValue(
            val calculation: Calculation,
            val comparison: Comparison,
            val value: Double?,
        ) : Matcher

        @Serializable
        public data class AnyOf(
            val matchers: List<Matcher>,
        ) : Matcher

        @Serializable
        public data object First : Matcher

        @Serializable
        public data object FirstTime : Matcher
    }

    public enum class ColumnType { TIME, NUMBER, STRING, BOOLEAN, NESTED }

    public enum class Comparison { EQUAL, NOT_EQUAL, GREATER, GREATER_OR_EQUAL, LOWER, LOWER_OR_EQUAL }
}
