package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

/** The rules of Prometheus with their alerts. The texts of the filter can have variables in them. */
@Serializable
public data class AlertListContent(
    val view: View = View.RULES,
    /** The largest number of rules. It has no effect on groups and on the number. */
    val limit: Int = 20,
    val order: Order = Order.NAME,
    /** Only the rules that name this dashboard in an annotation. */
    val isOfDashboard: Boolean = false,
    /** A part of the name of a rule. */
    val name: String = "",
    /** Matchers for the labels of an alert, for example `{severity="critical"}`. */
    val matchers: String = "",
    val states: Set<State> = setOf(State.FIRING, State.PENDING),
    /** Also shows a rule that has no alert, if the filter accepts its state. */
    val hasQuietRules: Boolean = false,
    /** The alerts with equal values of these labels are one group. */
    val groups: List<String> = emptyList(),
    val origin: Origin = Origin.Any,
) : PanelContent.Listing {
    override val hasResult: Boolean get() = false

    public enum class View { RULES, RULES_AND_ALERTS, GROUPS, NUMBER }

    public enum class Order { NAME, NAME_REVERSED, IMPORTANCE, OLDEST, NEWEST }

    public enum class State { FIRING, PENDING, INACTIVE }

    /** Whose rules the panel asks for. */
    @Serializable
    public sealed interface Origin {
        @Serializable
        public data object Any : Origin

        /** The rules that Grafana manages itself. */
        @Serializable
        public data object Grafana : Origin

        /** The rules of Grafana that are in the folder [title]. */
        @Serializable
        public data class Folder(
            val title: String,
        ) : Origin

        @Serializable
        public data class Source(
            val name: String,
            val uid: String = name,
        ) : Origin
    }
}
