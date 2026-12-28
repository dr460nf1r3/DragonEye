package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

@Serializable
public data class AlertItems(
    val sections: List<Section>,
    /** The number of the rules that the filter accepts, also of those above the limit. */
    val count: Int,
    /** What the panel shows in Grafana and the app does not read. */
    val unread: Unread? = null,
) : PanelItems {
    @Serializable
    public data class Section(
        /** The labels of a group. Null for the alerts that are in no group. */
        val labels: Map<String, String>?,
        val rows: List<Row>,
    )

    /** A rule, or one alert of it. */
    @Serializable
    public data class Row(
        val name: String,
        val state: AlertListContent.State,
        /** The start of the oldest alert. Null for a rule that has none. */
        @Serializable(InstantSerializer::class)
        val since: Instant?,
        /** What the alerts of this row have in common, without the name. */
        val labels: Map<String, String>,
        /** Null for an alert. */
        val alerts: Alerts? = null,
    )

    /** The number of the alerts of a rule. The filter of the panel does not accept the [hidden] ones. */
    @Serializable
    public data class Alerts(
        val shown: Int,
        val hidden: Int,
    )

    @Serializable
    public data class Unread(
        val kind: Kind,
        /** The name of the folder or of the data source. */
        val name: String = "",
    ) {
        public enum class Kind {
            /** The panel asks for all rules, so its rows are complete only without rules of Grafana. */
            ALSO_GRAFANA,
            GRAFANA,
            FOLDER,
            SOURCE,

            /** An alert of Prometheus has none of the states that the panel shows. */
            STATES,
        }
    }
}
