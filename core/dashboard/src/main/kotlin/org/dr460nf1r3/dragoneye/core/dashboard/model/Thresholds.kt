package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

@Serializable
public data class Thresholds(
    val mode: Mode,
    val steps: List<Step>,
) {
    public enum class Mode { ABSOLUTE, PERCENTAGE }

    /** The first step has no [start], because it covers all values below the second one. */
    @Serializable
    public data class Step(
        val start: Double?,
        val color: String,
    )
}
