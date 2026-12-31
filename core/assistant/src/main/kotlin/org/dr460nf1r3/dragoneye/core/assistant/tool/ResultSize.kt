package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.Serializable

/** How much the model got. */
@Serializable
public data class ResultSize(
    val count: Int,
    val unit: Unit,
    /** True if the stack has more than the model got. */
    val isPartial: Boolean = false,
) {
    @Serializable
    public enum class Unit {
        ALERTS,
        OCCURRENCES,
        SILENCES,
        SERIES,
        ROWS,
        METRICS,
        LABELS,
        VALUES,
        LINES,
        RULES,
        TARGETS,
        SERVICES,
        DASHBOARDS,
        PANELS,
        ANNOTATIONS,
        DATA_SOURCES,
    }
}
