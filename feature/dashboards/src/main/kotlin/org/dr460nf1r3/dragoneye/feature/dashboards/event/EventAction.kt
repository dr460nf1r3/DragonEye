package org.dr460nf1r3.dragoneye.feature.dashboards.event

/** What the user or the layout of a dashboard changes in its annotations and alert states. */
internal sealed interface EventAction {
    data class SwitchQuery(
        val name: String,
        val isOn: Boolean,
    ) : EventAction

    data class SwitchAlertStates(
        val isOn: Boolean,
    ) : EventAction

    /** The [width] in dp of the space for the charts. */
    data class Measure(
        val width: Int,
    ) : EventAction
}
