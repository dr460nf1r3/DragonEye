package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** Replaces a value with a text or gives it a colour. */
@Serializable
public sealed interface ValueMapping {
    public val display: Display

    @Serializable
    public data class Exact(
        val value: String,
        override val display: Display,
    ) : ValueMapping

    /** A missing border means that the range is open on that side. */
    @Serializable
    public data class Range(
        val from: Double?,
        val to: Double?,
        override val display: Display,
    ) : ValueMapping

    @Serializable
    public data class Pattern(
        val pattern: String,
        override val display: Display,
    ) : ValueMapping

    @Serializable
    public data class Special(
        val match: Match,
        override val display: Display,
    ) : ValueMapping {
        public enum class Match { NULL, NAN, NULL_OR_NAN, TRUE, FALSE, EMPTY }
    }

    @Serializable
    public data class Display(
        val text: String?,
        val color: String?,
    )
}
