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

        @Serializable
        public data class ByFrameRefId(
            val refId: String,
        ) : Matcher
    }

    public enum class ColumnType { TIME, NUMBER, STRING, BOOLEAN }
}
