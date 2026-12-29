package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** The data source of a target that Grafana itself calculates from the results of the other targets. */
public const val SERVER_EXPRESSION_SOURCE: String = "__expr__"

/** One query of a panel. */
@Serializable
public data class Target(
    val refId: String,
    val sourceUid: String,
    /**
     * The query text. The data source itself replaces the `$__interval` and `$__range` macros in it. For a server
     * expression, it is the formula or the reference ID of the target that the expression uses.
     */
    val expression: String,
    val legend: String?,
    val isInstant: Boolean,
    val isRange: Boolean,
    val format: String,
    val minStep: String?,
    /** The query as the dashboard has it, with the options that the app does not know. */
    val model: JsonObject,
    /** The distance between two points after the server expression "resample", for example `10s`. */
    val resampleWindow: String? = null,
    /** The labels that the server adds to each aggregation of the query. */
    val groups: List<String> = emptyList(),
    /** Only for a target with the source [SHARED_PANEL_SOURCE]. */
    val shared: SharedPanel? = null,
    /** Null if the data source is not Loki. */
    val loki: LokiOptions? = null,
    /** The type of the data source, for example `prometheus`. Null if neither Grafana nor the dashboard gives it. */
    val sourceType: String? = null,
) {
    /** The other options of an expression are only in the [model], because Grafana also sends them as they are. */
    val isServerExpression: Boolean
        get() = sourceUid == SERVER_EXPRESSION_SOURCE
}
