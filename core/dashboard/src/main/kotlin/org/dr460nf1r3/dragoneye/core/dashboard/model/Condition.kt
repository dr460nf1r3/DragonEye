package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public sealed interface Condition {
    @Serializable
    public data class OnVariable(
        val name: String,
        val comparison: Comparison,
        val value: String,
    ) : Condition {
        public enum class Comparison { EQUALS, NOT_EQUALS, MATCHES, NOT_MATCHES }
    }

    /** Met if the panel has data, or if it has none when [isExpected] is false. */
    @Serializable
    public data class OnData(
        val isExpected: Boolean,
    ) : Condition

    /** Met if the time range is not longer than [longest], for example `7d`. */
    @Serializable
    public data class OnTimeRange(
        val longest: String,
    ) : Condition
}
