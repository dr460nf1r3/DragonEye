package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** One table of a result. All columns have the same length. A time series is a time column and a number column. */
@Serializable
public data class Frame(
    val refId: String,
    val name: String?,
    val fields: List<Field>,
    /** Null if the source does not say what the frame is. */
    val type: Type? = null,
    /** The number that stands for a frame in a cell of a table, for example the last one of its series. */
    val value: Double? = null,
) {
    /** What the fields of a frame mean to each other. Grafana has it in the `meta` of the frame. */
    public enum class Type {
        /** One time column and a number column for each series. */
        TIME_SERIES_WIDE,

        /** One time column, and the labels of the series in text columns. */
        TIME_SERIES_LONG,

        /** One frame for each series. */
        TIME_SERIES_MULTI,

        /** The first field is the horizontal axis, and each other field is one bucket. */
        HEATMAP_ROWS,

        /** Each row is one cell with its limits and its count. */
        HEATMAP_CELLS,

        /** Each row is one bucket with its limits. */
        HISTOGRAM,

        /** Each row is one line of a log. */
        LOG_LINES,

        /** Each row is one span of a trace. */
        SPANS,
    }
}
