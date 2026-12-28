package org.dr460nf1r3.dragoneye.core.dashboard.model

/** What the log screen can show for a panel. The variables of the dashboard have their values. */
public sealed interface PanelLogs {
    /** The period of the panel, which can be another one than that of the dashboard. */
    public val window: TimeWindow

    /** One query of a panel with log lines. */
    public data class Lines(
        val refId: String,
        val expression: String,
        /** The UID of the Loki data source of the query. */
        val source: String,
        override val window: TimeWindow,
    ) : PanelLogs

    /** A query for Prometheus, whose labels Loki can have too. */
    public data class Related(
        val promql: String,
        override val window: TimeWindow,
    ) : PanelLogs
}
