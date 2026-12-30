package org.dr460nf1r3.dragoneye.core.dashboard.model

/**
 * A query of a panel that gives numbers, with the values of the variables. The macros of the data source are still in
 * it.
 */
public data class PanelExpression(
    val refId: String,
    val expression: String,
    /** False for an instant query. */
    val isGraph: Boolean,
    /** The period of the panel, which can be another one than that of the dashboard. */
    val window: TimeWindow,
    /** The UID of the Loki data source of a LogQL query. Null for a query of the Prometheus of the profile. */
    val lokiSource: String? = null,
)
